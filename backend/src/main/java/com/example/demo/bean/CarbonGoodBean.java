package com.example.demo.bean;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarbonGoodBean {
    private String id;
    private String name;
    private long price;
    private long count;
    private boolean effectivity;
}

