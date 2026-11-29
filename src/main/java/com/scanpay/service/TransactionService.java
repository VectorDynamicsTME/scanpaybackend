package com.scanpay.service;

import com.scanpay.dto.response.TransactionResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionService {
    public List<TransactionResponse> getUserTransactions(Long id, int page, int size) {
        return List.of();
    }
}
