package com.example.demo.bean;

import lombok.Data;

@Data
public class PurchaseRequest {
    private String sn;
    private String deviceId;
    private String snCode;
    private Long endTime;
    private Integer price;
    private String token;
}
