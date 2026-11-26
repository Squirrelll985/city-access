package com.gaokao.controller;

import com.gaokao.common.R;
import com.gaokao.entity.AssessmentQuestion;
import com.gaokao.entity.AssessmentResult;
import com.gaokao.security.PublicApi;
import com.gaokao.security.UserContext;
import com.gaokao.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 考生个性分析测评
 */
@RestController
@RequestMapping("/api/assessment")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;

    @PublicApi
    @GetMapping("/questions")
    public R<List<AssessmentQuestion>> questions() {
        return R.ok(assessmentService.questions());
    }

    @PostMapping("/submit")
    public R<AssessmentResult> submit(@RequestBody Map<String, Map<String, String>> body) {
        Map<String, String> answers = body.get("answers");
        return R.ok("测评完成", assessmentService.submit(UserContext.userId(), answers));
    }

    @GetMapping("/latest")
    public R<AssessmentResult> latest() {
        return R.ok(assessmentService.latest(UserContext.userId()));
    }

    @GetMapping("/history")
    public R<List<AssessmentResult>> history() {
        return R.ok(assessmentService.history(UserContext.userId()));
    }
}
