package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.entity.Message;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.MessageService;
import com.campus.lostfound.service.UserService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 留言评论
 */
@RestController
@RequestMapping("/api/message")
public class MessageController {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private MessageService messageService;

    @Resource
    private UserService userService;

    /**
     * 发表留言
     */
    @PostMapping
    public Result save(@RequestBody Message message) {
        if (!StringUtils.hasText(message.getContent())) {
            return Result.error("留言内容不能为空");
        }
        if (!StringUtils.hasText(message.getItemType()) || message.getItemId() == null) {
            return Result.error("留言对象不能为空");
        }
        message.setMessageId(null);
        message.setUserId(UserContext.getUserId());
        if (message.getParentId() == null) {
            message.setParentId(0L);
        }
        message.setCreateTime(LocalDateTime.now());
        messageService.save(message);
        return Result.ok("留言成功");
    }

    /**
     * 某条信息下的留言列表
     */
    @GetMapping
    public Result list(@RequestParam String itemType, @RequestParam Long itemId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getItemType, itemType)
                .eq(Message::getItemId, itemId)
                .orderByAsc(Message::getCreateTime);
        List<Message> list = messageService.list(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Message message : list) {
            Map<String, Object> map = new HashMap<>(8);
            map.put("messageId", message.getMessageId());
            map.put("userId", message.getUserId());
            map.put("content", message.getContent());
            map.put("parentId", message.getParentId());
            map.put("createTime", message.getCreateTime() == null ? "" : message.getCreateTime().format(DATE_TIME));
            User user = userService.getById(message.getUserId());
            String name = "";
            if (user != null) {
                name = user.getRealName() != null && !user.getRealName().isEmpty()
                        ? user.getRealName() : user.getUsername();
            }
            map.put("userName", name);
            result.add(map);
        }
        return Result.ok(result);
    }

    /**
     * 删除留言（本人或管理员）
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        Message message = messageService.getById(id);
        if (message == null) {
            return Result.error("留言不存在");
        }
        if (!UserContext.isAdmin() && !message.getUserId().equals(UserContext.getUserId())) {
            return Result.error("无权删除该留言");
        }
        messageService.removeById(id);
        return Result.ok("删除成功");
    }
}
