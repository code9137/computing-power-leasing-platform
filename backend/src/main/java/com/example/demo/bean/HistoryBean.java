package com.example.demo.bean;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistoryBean {
    Long id;
    String username;
    long start_time;
    long end_time;
    String sn;
    int price;
}
