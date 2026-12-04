package com.example.demo.bean;

import lombok.Data;

@Data
//租借Bean
public class RentalBean {
    String username;    //用户名
    Long time;  //开始时间
    Long end_time;    //结束时间
    String lease;       //SN码
    String price;       //价格
}
