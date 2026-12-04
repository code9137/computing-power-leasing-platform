package com.example.demo.service;

import com.example.demo.dao.Result;

public interface Buy {
    //注意: 需要调用多个合约的方法
    //租借
    Result buy(String token, String SN, Long end_time, int price);

    //续租,
    Result xvzhu(String token,String SN,Long end_time,int price);



    //结束订单/退租
    Result end(String token,String SN);

    //供应端按设备SN结束订单
    Result endBySnForProvider(String token, String sn);

    //查询当前租赁
    Result queryCurrent(String token);

    //查询历史订单
    Result queryHistory(String token);

    //查询全部当前租赁（供应端）
    Result queryCurrentAll(String token);

    //查询全部历史订单（供应端）
    Result queryHistoryAll(String token);
}
