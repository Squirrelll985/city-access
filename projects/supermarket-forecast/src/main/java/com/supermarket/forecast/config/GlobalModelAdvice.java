package com.supermarket.forecast.config;

import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.mapper.AlertRecordMapper;
import com.supermarket.forecast.mapper.ReplenishmentPlanMapper;
import com.supermarket.forecast.service.StoreService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;

/**
 * 为页面模板准备公共数据：当前用户、门店、预警数量等。
 */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {

    private final StoreService storeService;
    private final AlertRecordMapper alertMapper;
    private final ReplenishmentPlanMapper planMapper;

    @ModelAttribute
    public void common(HttpServletRequest request, Model model) {
        if (request.getRequestURI().startsWith("/api/")) {
            return;
        }
        HttpSession session = request.getSession(false);
        LoginUser user = SessionUtil.user(session);
        if (user == null) {
            return;
        }
        Long storeId = SessionUtil.storeId(session);
        model.addAttribute("currentUser", user);
        model.addAttribute("stores", storeService.listAll());
        model.addAttribute("currentStoreId", storeId);
        model.addAttribute("currentStore", storeId == null ? null : storeService.getById(storeId));
        model.addAttribute("alertCount", storeId == null ? 0 : alertMapper.countUnhandled(storeId));
        model.addAttribute("pendingPlanCount", storeId == null ? 0 : planMapper.countPending(storeId));
        model.addAttribute("today", LocalDate.now());
    }
}
