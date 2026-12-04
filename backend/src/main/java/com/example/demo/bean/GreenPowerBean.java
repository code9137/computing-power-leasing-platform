package com.example.demo.bean;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigInteger;

@Data
@AllArgsConstructor
@NoArgsConstructor
//这是绿色证书详细信息的Bean
//1000度电一张
public class GreenPowerBean {
    int id ;
    String type;//发电类型  水电 风力
    String address;//发电地址

    BigInteger time_start;//开始时间
    BigInteger time_end;//结束时间

    BigInteger power;//发电量(度)

    String power_type;
    String power_address;//电力公司位置

    String sign;         //签发机构
    BigInteger generateAmount;//价格
}
