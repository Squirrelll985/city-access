package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.entity.Store;
import com.supermarket.forecast.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 门店管理。
 */
@Controller
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @GetMapping("/store")
    public String page(Model model) {
        model.addAttribute("list", storeService.listAll());
        model.addAttribute("activeMenu", "store");
        return "store";
    }

    @PostMapping("/api/store/save")
    @ResponseBody
    public Result<Void> save(@ModelAttribute Store store,
                             @RequestParam(defaultValue = "true") boolean create) {
        storeService.save(store, create);
        return Result.ok();
    }
}
