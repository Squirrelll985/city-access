package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.community.common.BusinessException;
import com.campus.community.dto.MessageDTO;
import com.campus.community.entity.PrivateMessage;
import com.campus.community.entity.SysUser;
import com.campus.community.mapper.PrivateMessageMapper;
import com.campus.community.mapper.SysUserMapper;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.MessageService;
import com.campus.community.vo.ConversationVO;
import com.campus.community.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final PrivateMessageMapper messageMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<ConversationVO> conversations() {
        Long userId = getCurrentUserId();
        List<PrivateMessage> messages = messageMapper.selectList(new LambdaQueryWrapper<PrivateMessage>()
                .and(w -> w.eq(PrivateMessage::getSenderId, userId).or().eq(PrivateMessage::getReceiverId, userId))
                .orderByDesc(PrivateMessage::getCreateTime));
        Map<Long, ConversationVO> map = new LinkedHashMap<>();
        for (PrivateMessage msg : messages) {
            Long otherId = msg.getSenderId().equals(userId) ? msg.getReceiverId() : msg.getSenderId();
            if (!map.containsKey(otherId)) {
                ConversationVO vo = new ConversationVO();
                vo.setUserId(otherId);
                SysUser other = userMapper.selectById(otherId);
                if (other != null) {
                    vo.setNickname(other.getNickname());
                    vo.setAvatar(other.getAvatar());
                }
                vo.setLastMessage(msg.getContent());
                vo.setLastTime(msg.getCreateTime());
                vo.setIsTop(msg.getIsTop());
                long unread = messageMapper.selectCount(new LambdaQueryWrapper<PrivateMessage>()
                        .eq(PrivateMessage::getSenderId, otherId)
                        .eq(PrivateMessage::getReceiverId, userId)
                        .eq(PrivateMessage::getIsRead, 0));
                vo.setUnreadCount((int) unread);
                map.put(otherId, vo);
            }
        }
        return new ArrayList<>(map.values());
    }

    @Override
    public List<MessageVO> getConversation(Long userId) {
        Long currentId = getCurrentUserId();
        List<PrivateMessage> messages = messageMapper.selectList(new LambdaQueryWrapper<PrivateMessage>()
                .and(w -> w.and(w1 -> w1.eq(PrivateMessage::getSenderId, currentId).eq(PrivateMessage::getReceiverId, userId))
                        .or(w2 -> w2.eq(PrivateMessage::getSenderId, userId).eq(PrivateMessage::getReceiverId, currentId)))
                .orderByAsc(PrivateMessage::getCreateTime));
        messages.stream().filter(m -> m.getReceiverId().equals(currentId) && m.getIsRead() == 0)
                .forEach(m -> { m.setIsRead(1); messageMapper.updateById(m); });
        return messages.stream().map(m -> toVO(m, currentId)).collect(Collectors.toList());
    }

    @Override
    public void send(MessageDTO dto) {
        if (dto.getReceiverId() == null) throw new BusinessException("接收者不能为空");
        PrivateMessage msg = new PrivateMessage();
        msg.setSenderId(getCurrentUserId());
        msg.setReceiverId(dto.getReceiverId());
        msg.setContent(dto.getContent());
        msg.setIsRead(0);
        msg.setIsTop(0);
        messageMapper.insert(msg);
    }

    @Override
    public void markRead(Long id) {
        PrivateMessage msg = messageMapper.selectById(id);
        if (msg != null) { msg.setIsRead(1); messageMapper.updateById(msg); }
    }

    @Override
    public void delete(Long id) {
        messageMapper.deleteById(id);
    }

    @Override
    public Long unreadCount() {
        return messageMapper.selectCount(new LambdaQueryWrapper<PrivateMessage>()
                .eq(PrivateMessage::getReceiverId, getCurrentUserId())
                .eq(PrivateMessage::getIsRead, 0));
    }

    private MessageVO toVO(PrivateMessage msg, Long currentId) {
        MessageVO vo = new MessageVO();
        BeanUtils.copyProperties(msg, vo);
        vo.setIsSelf(msg.getSenderId().equals(currentId));
        SysUser sender = userMapper.selectById(msg.getSenderId());
        if (sender != null) {
            vo.setSenderName(sender.getNickname());
            vo.setSenderAvatar(sender.getAvatar());
        }
        return vo;
    }

    private Long getCurrentUserId() {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, SecurityUtils.getCurrentUsername())).getId();
    }
}
