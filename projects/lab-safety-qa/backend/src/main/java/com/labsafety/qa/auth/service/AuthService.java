package com.labsafety.qa.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.labsafety.qa.auth.dto.AuthResponse;
import com.labsafety.qa.auth.dto.ChangePasswordRequest;
import com.labsafety.qa.auth.dto.LoginRequest;
import com.labsafety.qa.auth.dto.ProfileVO;
import com.labsafety.qa.auth.dto.RegisterRequest;
import com.labsafety.qa.auth.dto.UserVO;
import com.labsafety.qa.auth.entity.SysUser;
import com.labsafety.qa.auth.mapper.SysUserMapper;
import com.labsafety.qa.chat.entity.ChatMessage;
import com.labsafety.qa.chat.entity.ChatSession;
import com.labsafety.qa.chat.mapper.ChatMessageMapper;
import com.labsafety.qa.chat.mapper.ChatSessionMapper;
import com.labsafety.qa.common.BizException;
import com.labsafety.qa.config.AppProperties;
import com.labsafety.qa.security.JwtService;
import com.labsafety.qa.security.TokenBlacklistService;
import com.labsafety.qa.security.UserPrincipal;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;
    private final AppProperties properties;

    public AuthService(SysUserMapper userMapper, ChatSessionMapper sessionMapper, ChatMessageMapper messageMapper,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       TokenBlacklistService blacklistService, AppProperties properties) {
        this.userMapper = userMapper;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String role = request.getRole() == null ? "USER" : request.getRole();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (user == null || !role.equals(user.getRoleCode())) {
            throw BizException.unauthorized("账号或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw BizException.forbidden("账号已停用，请联系管理员");
        }
        LocalDateTime now = LocalDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            long minutes = Math.max(1, java.time.Duration.between(now, user.getLockedUntil()).toMinutes() + 1);
            throw new BizException(42300, "账号已锁定，请" + minutes + "分钟后重试", HttpStatus.LOCKED);
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int failures = user.getFailedAttempts() == null ? 0 : user.getFailedAttempts();
            failures++;
            int max = properties.getSecurity().getMaxLoginFailures();
            if (failures >= max) {
                user.setFailedAttempts(0);
                user.setLockedUntil(now.plusMinutes(properties.getSecurity().getLockMinutes()));
                userMapper.updateById(user);
                throw new BizException(42300, "连续失败" + max + "次，账号已锁定"
                        + properties.getSecurity().getLockMinutes() + "分钟", HttpStatus.LOCKED);
            }
            user.setFailedAttempts(failures);
            userMapper.updateById(user);
            throw BizException.unauthorized("账号或密码错误，还可尝试" + (max - failures) + "次");
        }
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userMapper.updateById(user);
        JwtService.TokenInfo token = jwtService.generate(user);
        return new AuthResponse(token.token(), token.expiresIn(), UserVO.from(user));
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw BizException.badRequest("两次输入的密码不一致");
        }
        String username = request.getUsername().trim();
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)) > 0) {
            throw BizException.conflict("用户名已被占用");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(request.getNickname().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRoleCode("USER");
        user.setAvatar("/avatars/default-user.svg");
        user.setStatus("ACTIVE");
        user.setFailedAttempts(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw BizException.conflict("用户名已被占用");
        }
        JwtService.TokenInfo token = jwtService.generate(user);
        return new AuthResponse(token.token(), token.expiresIn(), UserVO.from(user));
    }

    public UserVO me(UserPrincipal principal) {
        SysUser user = requireUser(principal.getId());
        return UserVO.from(user);
    }

    public ProfileVO profile(UserPrincipal principal) {
        SysUser user = requireUser(principal.getId());
        List<ChatSession> sessions = sessionMapper.selectList(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, user.getId()));
        long sessionCount = sessions.size();
        long questionCount = 0;
        if (!sessions.isEmpty()) {
            List<Long> ids = sessions.stream().map(ChatSession::getId).toList();
            questionCount = messageMapper.selectCount(new LambdaQueryWrapper<ChatMessage>()
                    .in(ChatMessage::getSessionId, ids)
                    .eq(ChatMessage::getRoleCode, "USER"));
        }
        return new ProfileVO(user.getId(), user.getUsername(), user.getNickname(), user.getAvatar(),
                user.getRoleCode(), user.getCreatedAt(), sessionCount, questionCount);
    }

    @Transactional
    public void changePassword(UserPrincipal principal, ChangePasswordRequest request) {
        SysUser user = requireUser(principal.getId());
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw BizException.badRequest("原密码不正确");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw BizException.badRequest("新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        blacklistService.blacklist(principal.getJti(), principal.getExpiration());
    }

    public void logout(UserPrincipal principal) {
        if (principal != null) {
            blacklistService.blacklist(principal.getJti(), principal.getExpiration());
        }
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.unauthorized("用户不存在或已被删除");
        }
        return user;
    }
}
