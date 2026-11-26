package com.gaokao.controller;

import com.gaokao.common.R;
import com.gaokao.entity.AiHotword;
import com.gaokao.security.PublicApi;
import com.gaokao.security.UserContext;
import com.gaokao.service.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** AI 志愿助手「小志」 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PublicApi
    @GetMapping("/hotwords")
    public R<List<AiHotword>> hotwords() {
        return R.ok(aiService.hotwords());
    }

    @PublicApi
    @PostMapping("/chat")
    public R<Map<String, Object>> chat(@RequestBody Map<String, String> body) {
        String question = body.get("question");
        if (question == null || question.isBlank()) {
            return R.fail(400, "请输入问题");
        }
        question = question.trim();
        if (question.length() > 300) {
            return R.fail(400, "问题太长了，请控制在 300 字以内");
        }
        Long userId = UserContext.get() == null ? null : UserContext.get().getUserId();
        String answer = aiService.chat(userId, question);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("question", question);
        resp.put("answer", answer);
        return R.ok(resp);
    }

    @PublicApi
    @PostMapping("/hotwords/{id}/click")
    public R<Void> click(@PathVariable Long id) {
        aiService.clickHotword(id);
        return R.ok();
    }
}
