package com.example.demo.bean;

import lombok.*;

/** 未完成
 * 这是算力设备的信息
 * */
@Data
@AllArgsConstructor
@NoArgsConstructor
@RequiredArgsConstructor
public class LeaseBean {
    @NonNull
    String sn;      //设备SN码,唯一标识

    // 是否绿色电力设备
    Integer green_power;

    // 设备信息哈希
    String hash;

    String cpu;
    String gpu;
    String memory;

    //设备功耗(单位:度)
    Double power;
    Double temperature;

    //是否 0在线上架/1租赁中/2维修下架
    String onLine;
    String statusDetail;

    //上次更新信息的哈希值(防篡改)
    String last_update_hash;


    //出售金额
    Integer price;
}
