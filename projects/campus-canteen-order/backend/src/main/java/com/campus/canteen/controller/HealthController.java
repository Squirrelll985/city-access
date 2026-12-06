package com.campus.canteen.controller;

import com.campus.canteen.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    /**
     * 不查库，用于确认后端已启动、地址与端口正确。
     */
    @GetMapping("/ping")
    public ApiResponse<Map<String, String>> ping() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("status", "ok");
        return ApiResponse.ok(m);
    }
}
