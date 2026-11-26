package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.mapper.SaleOrderItemMapper;
import com.supermarket.forecast.service.SaleService;
import com.supermarket.forecast.vo.SaleOrderVO;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 销售流水查询。
 */
@Controller
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;
    private final SaleOrderItemMapper itemMapper;

    @GetMapping("/sale")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) String kw,
                       @RequestParam(required = false) String startDate,
                       @RequestParam(required = false) String endDate,
                       Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        PageData<SaleOrderVO> data = saleService.page(page, size, storeId, kw, startDate, endDate);
        model.addAttribute("page", data);
        model.addAttribute("kw", kw);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("activeMenu", "sale");
        return "sale";
    }

    @GetMapping("/api/sale/items")
    @ResponseBody
    public Result<?> items(@RequestParam Long orderId) {
        return Result.ok(itemMapper.selectByOrderId(orderId));
    }
}
