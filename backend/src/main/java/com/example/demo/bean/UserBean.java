package com.example.demo.bean;

import lombok.*;



@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserBean {
    String username;
    String password;

    String idCardNumber;
    String phoneNumber;

    Integer type;//类型

    Integer money;//钱包
    Integer carbon_points;//碳积分
    Integer last_carbon_award_points;//最近一次发放积分
    Long last_carbon_award_at;//最近一次发放时间(毫秒时间戳)


    String user_address;//用户地址 因为实际中普通用户不会有合约地址,所以不需要使用


}
