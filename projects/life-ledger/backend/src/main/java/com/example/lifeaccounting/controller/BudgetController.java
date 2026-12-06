package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.ApiResponse;
import com.example.lifeaccounting.dto.BudgetRequest;
import com.example.lifeaccounting.entity.Budget;
import com.example.lifeaccounting.service.BudgetService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController extends BaseController {
    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public ApiResponse<List<Budget>> list(HttpServletRequest request, String month) {
        return ApiResponse.ok(budgetService.list(userId(request), month));
    }

    @PostMapping
    public ApiResponse<Budget> create(HttpServletRequest request, @RequestBody BudgetRequest budgetRequest) {
        return ApiResponse.ok(budgetService.create(userId(request), budgetRequest));
    }
}
