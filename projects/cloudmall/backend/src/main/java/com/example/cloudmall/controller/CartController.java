package com.example.cloudmall.controller;

import com.example.cloudmall.common.Result;
import com.example.cloudmall.common.UserContext;
import com.example.cloudmall.dto.CartDTO;
import com.example.cloudmall.service.CartService;
import com.example.cloudmall.vo.CartItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public Result<List<CartItemVO>> list() {
        return Result.ok(cartService.list(UserContext.userId()));
    }

    @GetMapping("/count")
    public Result<Long> count() {
        return Result.ok(cartService.count(UserContext.userId()));
    }

    @PostMapping
    public Result<Void> add(@RequestBody CartDTO dto) {
        cartService.add(UserContext.userId(), dto.getProductId(),
                dto.getQuantity() == null ? 1 : dto.getQuantity());
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody CartDTO dto) {
        cartService.update(UserContext.userId(), id, dto.getQuantity(), dto.getChecked());
        return Result.ok();
    }

    @DeleteMapping
    public Result<Void> remove(@RequestParam List<Long> ids) {
        cartService.remove(UserContext.userId(), ids);
        return Result.ok();
    }

    @PutMapping("/check-all")
    public Result<Void> checkAll(@RequestParam Integer checked) {
        cartService.checkAll(UserContext.userId(), checked);
        return Result.ok();
    }
}
