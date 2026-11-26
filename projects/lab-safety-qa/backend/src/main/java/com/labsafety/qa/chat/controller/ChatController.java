package com.labsafety.qa.chat.controller;

import com.labsafety.qa.chat.dto.AskRequest;
import com.labsafety.qa.chat.dto.MessageVO;
import com.labsafety.qa.chat.dto.SessionVO;
import com.labsafety.qa.chat.service.ChatService;
import com.labsafety.qa.common.ApiResponse;
import com.labsafety.qa.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/session")
    public ApiResponse<SessionVO> createSession(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(chatService.createSession(principal.getId()));
    }

    @GetMapping("/session")
    public ApiResponse<List<SessionVO>> sessions(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(chatService.listSessions(principal.getId()));
    }

    @DeleteMapping("/session/{id}")
    public ApiResponse<Void> deleteSession(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        chatService.deleteSession(principal.getId(), id);
        return ApiResponse.ok();
    }

    @GetMapping("/session/{id}/messages")
    public ApiResponse<List<MessageVO>> messages(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Long id) {
        return ApiResponse.ok(chatService.messages(principal.getId(), id));
    }

    @PostMapping(value = "/session/{id}/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter ask(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                          @Valid @RequestBody AskRequest request) {
        SseEmitter emitter = new SseEmitter(180_000L);
        chatService.ask(principal.getId(), id, request.getQuestion(), emitter);
        return emitter;
    }
}
