package com.example.demo.dao;

import cn.hutool.json.JSONObject;
import com.example.demo.bean.LeaseBean;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 *      这是返回给前端的参数
 *          状态码: 200    表示执行成功/正常
 *                 500    表示合约错误
 *                 501    表示服务器后端错误
 *
 *
 * */
@Data
@AllArgsConstructor
public class Result<T> {
    int code;
    T data;
    String message;

    public static <T>Result <T>error_contract(){
        return new Result<T>(500,null,"contract has a error!");
    }
    public static <T>Result <T>error_contract(String message){
        return new Result<T>(500,null,message);
    }

    public static <T>Result <T>error_server(String message){
        return new Result<T>(501,null,message);
    }
    public static <T>Result <T>success(T data, String message){
        return new Result<T>(200, data,message);
    }
}
