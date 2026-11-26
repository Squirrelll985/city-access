package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.config.LoginUser;
import com.supermarket.forecast.service.InventoryService;
import com.supermarket.forecast.service.ProductService;
import com.supermarket.forecast.vo.InventoryVO;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

/**
 * 库存管理与出入库流水。
 */
@Controller
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final ProductService productService;

    @GetMapping("/inventory")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) String kw,
                       @RequestParam(required = false) Integer level,
                       Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        PageData<InventoryVO> data = inventoryService.page(page, size, storeId, kw, level);
        model.addAttribute("page", data);
        model.addAttribute("kw", kw);
        model.addAttribute("level", level);
        model.addAttribute("products", productService.listAll());
        model.addAttribute("activeMenu", "inventory");
        return "inventory";
    }

    @GetMapping("/inventory/txn")
    public String txnPage(@RequestParam(defaultValue = "1") long page,
                          @RequestParam(defaultValue = "10") long size,
                          @RequestParam(required = false) String txnType,
                          Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        PageData<Map<String, Object>> data = inventoryService.txnPage(page, size, storeId, txnType);
        model.addAttribute("page", data);
        model.addAttribute("txnType", txnType);
        model.addAttribute("activeMenu", "txn");
        return "txn";
    }

    @PostMapping("/api/inventory/adjust")
    @ResponseBody
    public Result<Void> adjust(@RequestParam Long productId,
                               @RequestParam String txnType,
                               @RequestParam int qty,
                               @RequestParam(required = false) String remark,
                               HttpSession session) {
        LoginUser user = SessionUtil.user(session);
        inventoryService.adjust(SessionUtil.storeId(session), productId, txnType, qty,
                user == null ? "系统" : user.getRealName(), remark);
        return Result.ok();
    }

    @PostMapping("/api/inventory/params")
    @ResponseBody
    public Result<Void> updateParams(@RequestParam Long productId,
                                     @RequestParam Integer safetyStock,
                                     @RequestParam Integer reorderPoint,
                                     @RequestParam Integer maxStock,
                                     HttpSession session) {
        inventoryService.updateParams(SessionUtil.storeId(session), productId,
                safetyStock, reorderPoint, maxStock);
        return Result.ok();
    }
}
