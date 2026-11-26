package com.labsafety.qa.op.controller;

import com.labsafety.qa.common.ApiResponse;
import com.labsafety.qa.common.PageResult;
import com.labsafety.qa.op.dto.Dashboard;
import com.labsafety.qa.op.dto.QaRecordVO;
import com.labsafety.qa.op.dto.UserRowVO;
import com.labsafety.qa.op.service.OpService;
import com.labsafety.qa.rag.service.RagIndexService;
import com.labsafety.qa.rag.service.RagSyncScheduler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/op")
public class OpController {

    private final OpService opService;
    private final RagIndexService ragIndexService;
    private final RagSyncScheduler ragSyncScheduler;

    public OpController(OpService opService, RagIndexService ragIndexService, RagSyncScheduler ragSyncScheduler) {
        this.opService = opService;
        this.ragIndexService = ragIndexService;
        this.ragSyncScheduler = ragSyncScheduler;
    }

    @GetMapping("/dashboard")
    public ApiResponse<Dashboard> dashboard() {
        return ApiResponse.ok(opService.dashboard());
    }

    @GetMapping("/qa/page")
    public ApiResponse<PageResult<QaRecordVO>> qaPage(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String start,
                                                       @RequestParam(required = false) String end,
                                                       @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(opService.qaPage(page, size, start, end, keyword));
    }

    @GetMapping("/user/page")
    public ApiResponse<PageResult<UserRowVO>> userPage(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(opService.userPage(page, size, keyword));
    }

    @GetMapping("/rag/status")
    public ApiResponse<Map<String, Object>> ragStatus() {
        return ApiResponse.ok(Map.of("vectorCount", ragIndexService.vectorCount()));
    }

    @PostMapping("/rag/rebuild")
    public ApiResponse<Void> rebuild() {
        ragSyncScheduler.rebuildAll();
        return ApiResponse.ok();
    }
}
