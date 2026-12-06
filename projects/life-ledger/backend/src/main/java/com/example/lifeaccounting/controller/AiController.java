package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.*;
import com.example.lifeaccounting.service.AiService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController extends BaseController {
    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/parse")
    public ApiResponse<Object> parse(HttpServletRequest request, @RequestBody AiParseRequest parseRequest) {
        return ApiResponse.ok(aiService.parse(userId(request), parseRequest));
    }

    @GetMapping("/recommendations")
    public ApiResponse<Object> recommendations(HttpServletRequest request) {
        return ApiResponse.ok(aiService.recommendations(userId(request)));
    }

    @PostMapping("/chat")
    public ApiResponse<Object> chat(HttpServletRequest request, @RequestBody ChatRequest chatRequest) {
        return ApiResponse.ok(aiService.chat(userId(request), chatRequest.question()));
    }
}
