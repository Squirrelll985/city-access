package com.example.lifeaccounting.service;

import com.example.lifeaccounting.dto.TransactionRequest;
import com.example.lifeaccounting.entity.Transaction;
import com.example.lifeaccounting.mapper.TransactionMapper;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TransactionService {
    private final TransactionMapper transactionMapper;

    public TransactionService(TransactionMapper transactionMapper) {
        this.transactionMapper = transactionMapper;
    }

    public List<Transaction> list(Long userId, String type, String keyword) {
        return transactionMapper.findByUserId(userId, type, keyword);
    }

    public Transaction create(Long userId, TransactionRequest request) {
        Transaction transaction = toEntity(userId, null, request);
        transactionMapper.insert(transaction);
        return transaction;
    }

    public void update(Long userId, Long id, TransactionRequest request) {
        transactionMapper.update(toEntity(userId, id, request));
    }

    public void delete(Long userId, Long id) {
        transactionMapper.deleteById(id, userId);
    }

    private Transaction toEntity(Long userId, Long id, TransactionRequest request) {
        Transaction transaction = new Transaction();
        transaction.setId(id);
        transaction.setUserId(userId);
        transaction.setCategoryId(request.categoryId());
        transaction.setType(request.type());
        transaction.setAmount(request.amount());
        transaction.setTransactionDate(request.transactionDate());
        transaction.setMerchant(request.merchant());
        transaction.setNote(request.note());
        transaction.setSource(request.source() == null ? "MANUAL" : request.source());
        transaction.setManualCategory(Boolean.TRUE.equals(request.manualCategory()));
        return transaction;
    }
}
