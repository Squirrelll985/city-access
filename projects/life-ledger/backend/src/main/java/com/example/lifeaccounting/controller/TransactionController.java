package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.ApiResponse;
import com.example.lifeaccounting.dto.TransactionRequest;
import com.example.lifeaccounting.entity.Transaction;
import com.example.lifeaccounting.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController extends BaseController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    public ApiResponse<List<Transaction>> list(HttpServletRequest request, String type, String keyword) {
        return ApiResponse.ok(transactionService.list(userId(request), type, keyword));
    }

    @PostMapping
    public ApiResponse<Transaction> create(HttpServletRequest request, @RequestBody TransactionRequest transactionRequest) {
        return ApiResponse.ok(transactionService.create(userId(request), transactionRequest));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(HttpServletRequest request, @PathVariable Long id, @RequestBody TransactionRequest transactionRequest) {
        transactionService.update(userId(request), id, transactionRequest);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(HttpServletRequest request, @PathVariable Long id) {
        transactionService.delete(userId(request), id);
        return ApiResponse.ok(null);
    }
}
