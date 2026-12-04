package com.example.demo.service;

import com.example.demo.dao.Result;

public interface CarbonCreditService {
    Result listGoods(String token);
    Result addGood(String token, String id, String name, Long price, Long count);
    Result addStock(String token, String id, Long count);
    Result consumeStock(String token, String id, Long count);
    Result redeem(String token, String id, Long count);
}
