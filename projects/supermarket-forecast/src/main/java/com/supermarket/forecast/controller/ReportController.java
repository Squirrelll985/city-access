package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.service.ReportService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 报表分析页面与数据接口。
 */
@Controller
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/report")
    public String page(Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        model.addAttribute("data", reportService.overview(storeId));
        model.addAttribute("activeMenu", "report");
        return "report";
    }

    @GetMapping("/api/report/data")
    @ResponseBody
    public Result<?> data(HttpSession session) {
        return Result.ok(reportService.overview(SessionUtil.storeId(session)));
    }
}
