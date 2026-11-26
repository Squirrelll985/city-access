package com.labsafety.qa.chat.controller;

import com.labsafety.qa.chat.dto.FeedbackRequest;
import com.labsafety.qa.chat.dto.FeedbackVO;
import com.labsafety.qa.chat.service.ChatService;
import com.labsafety.qa.common.ApiResponse;
import com.labsafety.qa.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final ChatService chatService;

    public FeedbackController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ApiResponse<FeedbackVO> feedback(@AuthenticationPrincipal UserPrincipal principal,
                                            @Valid @RequestBody FeedbackRequest request) {
        return ApiResponse.ok(chatService.feedback(principal.getId(), request));
    }
}
