package com.example.demo.service;


import com.example.demo.bean.GreenPowerBean;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;

public interface GreenPower {
    Result create(GreenPowerBean greenPower, String token);
    Result buyGreen( String token,String id,int amount);
    Result select(String token);
    Result market(String token);
    Result marketSellable(String token);
    Result marketOnChain(String token);
    Result certsByMachineSn(String token, String sn);
    Result myCertsOnChain(String token);
    Result LeaseBind(String sn,String token,int id);
    Result deleteCert(String token, int id);
}
