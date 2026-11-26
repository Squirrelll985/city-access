package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.miaoqu.common.BizException;
import com.miaoqu.common.Result;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.entity.Collect;
import com.miaoqu.entity.Product;
import com.miaoqu.entity.SysUser;
import com.miaoqu.entity.UserAddress;
import com.miaoqu.service.CatInfoService;
import com.miaoqu.service.CollectService;
import com.miaoqu.service.ProductService;
import com.miaoqu.service.SysUserService;
import com.miaoqu.service.UserAddressService;
import com.miaoqu.util.Md5Util;
import com.miaoqu.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人中心接口：资料、地址、收藏
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private SysUserService userService;

    @Autowired
    private UserAddressService addressService;

    @Autowired
    private CollectService collectService;

    @Autowired
    private CatInfoService catInfoService;

    @Autowired
    private ProductService productService;

    /**
     * 查询个人资料
     */
    @GetMapping("/info")
    public Result<SysUser> info() {
        SysUser user = userService.getById(UserContext.userId());
        if (user == null) {
            throw new BizException("用户信息不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 修改个人资料
     */
    @PutMapping("/info")
    public Result<Void> updateInfo(@RequestBody SysUser body) {
        SysUser user = new SysUser();
        user.setId(UserContext.userId());
        user.setNickname(body.getNickname());
        user.setPhone(body.getPhone());
        user.setEmail(body.getEmail());
        user.setGender(body.getGender());
        user.setAvatar(body.getAvatar());
        userService.updateById(user);
        return Result.success("资料已更新", null);
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    public Result<Void> password(@RequestBody Map<String, String> body) {
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (!StringUtils.hasText(oldPwd) || !StringUtils.hasText(newPwd)) {
            throw new BizException("请填写原密码和新密码");
        }
        if (newPwd.length() < 6) {
            throw new BizException("新密码长度不能少于6位");
        }
        SysUser user = userService.getById(UserContext.userId());
        if (!user.getPassword().equals(Md5Util.encrypt(oldPwd))) {
            throw new BizException("原密码不正确");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setPassword(Md5Util.encrypt(newPwd));
        userService.updateById(update);
        return Result.success("密码已修改，请重新登录", null);
    }

    /**
     * 收货地址列表
     */
    @GetMapping("/address/list")
    public Result<List<UserAddress>> addressList() {
        return Result.success(addressService.list(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getUserId, UserContext.userId())
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getId)));
    }

    /**
     * 新增或修改地址
     */
    @PostMapping("/address/save")
    public Result<Void> saveAddress(@RequestBody UserAddress address) {
        Long userId = UserContext.userId();
        address.setUserId(userId);
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            UserAddress reset = new UserAddress();
            reset.setIsDefault(0);
            addressService.update(reset, Wrappers.<UserAddress>lambdaUpdate()
                    .eq(UserAddress::getUserId, userId));
        }
        if (address.getId() == null) {
            addressService.save(address);
        } else {
            addressService.updateById(address);
        }
        return Result.success("保存成功", null);
    }

    /**
     * 删除地址
     */
    @DeleteMapping("/address/{id}")
    public Result<Void> deleteAddress(@PathVariable Long id) {
        addressService.remove(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getId, id).eq(UserAddress::getUserId, UserContext.userId()));
        return Result.success("已删除", null);
    }

    /**
     * 收藏或取消收藏
     */
    @PostMapping("/collect/toggle")
    public Result<Map<String, Object>> toggleCollect(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.userId();
        Integer targetType = Integer.valueOf(String.valueOf(body.get("targetType")));
        Long targetId = Long.valueOf(String.valueOf(body.get("targetId")));
        Collect exist = collectService.getOne(Wrappers.<Collect>lambdaQuery()
                .eq(Collect::getUserId, userId)
                .eq(Collect::getTargetType, targetType)
                .eq(Collect::getTargetId, targetId));
        boolean collected;
        if (exist == null) {
            Collect collect = new Collect();
            collect.setUserId(userId);
            collect.setTargetType(targetType);
            collect.setTargetId(targetId);
            collect.setCreateTime(LocalDateTime.now());
            collectService.save(collect);
            collected = true;
        } else {
            collectService.removeById(exist.getId());
            collected = false;
        }
        Map<String, Object> data = new HashMap<>(4);
        data.put("collected", collected);
        return Result.success(collected ? "已加入收藏" : "已取消收藏", data);
    }

    /**
     * 收藏列表
     */
    @GetMapping("/collect/list")
    public Result<List<Map<String, Object>>> collectList(@RequestParam(defaultValue = "1") Integer targetType) {
        List<Collect> list = collectService.list(Wrappers.<Collect>lambdaQuery()
                .eq(Collect::getUserId, UserContext.userId())
                .eq(Collect::getTargetType, targetType)
                .orderByDesc(Collect::getCreateTime));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Collect c : list) {
            Map<String, Object> item = new HashMap<>(8);
            item.put("collectId", c.getId());
            item.put("targetId", c.getTargetId());
            item.put("createTime", c.getCreateTime());
            if (targetType == 1) {
                CatInfo cat = catInfoService.getById(c.getTargetId());
                if (cat == null) {
                    continue;
                }
                item.put("title", cat.getName());
                item.put("cover", cat.getCover());
                item.put("desc", cat.getCatCharacter());
                item.put("status", cat.getStatus());
            } else {
                Product p = productService.getById(c.getTargetId());
                if (p == null) {
                    continue;
                }
                item.put("title", p.getName());
                item.put("cover", p.getCover());
                item.put("desc", p.getSubtitle());
                item.put("price", p.getPrice());
                item.put("status", p.getStatus());
            }
            result.add(item);
        }
        return Result.success(result);
    }
}
