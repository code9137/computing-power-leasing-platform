package com.example.demo.service;

import cn.hutool.json.JSONObject;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;

public interface UserService {
    Result<JSONObject> login(UserBean userBean);
    Result<JSONObject> register(UserBean userBean);
    Result<JSONObject> getUser(String token);
    //申请为算力公司
    Result applyLeaseCompany(String username);
    Result switchRole(String token, int type, String userAddress);
    Result addMoney(String token,int money);
}
