package com.campus.community.controller;

import com.campus.community.common.Result;
import com.campus.community.dto.MessageDTO;
import com.campus.community.service.MessageService;
import com.campus.community.vo.ConversationVO;
import com.campus.community.vo.MessageVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "私信消息")
@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @GetMapping("/conversations")
    public Result<List<ConversationVO>> conversations() {
        return Result.success(messageService.conversations());
    }

    @GetMapping("/conversations/{userId}")
    public Result<List<MessageVO>> conversation(@PathVariable Long userId) {
        return Result.success(messageService.getConversation(userId));
    }

    @PostMapping
    public Result<Void> send(@Valid @RequestBody MessageDTO dto) {
        messageService.send(dto);
        return Result.success();
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        messageService.markRead(id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        messageService.delete(id);
        return Result.success();
    }

    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.success(messageService.unreadCount());
    }
}
