package com.example.demo.util;


import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.Properties;


/**
 * 注: 未完成
 *
 *  用于执行Http请求,例如:访问WeBase的API接口
 * */
@Slf4j
public class HttpUtil {
    public static final String WEBASE_URL;
    public static final String CONTRACT_ADDRESS;
    public static final String CONTRACT_ABI;
    public static final String CONTRACT_NAME;
    public static final String CARBON_CONTRACT_ADDRESS;
    public static final String CARBON_CONTRACT_ABI;
    public static final String CARBON_CONTRACT_NAME;
    public static final String CARBON_MANAGER_ADDRESS;

    public static final String CONTRACT_USER_ABI="";
    public static final String CONTRACT_LEASE_ABI="";

    public static final String LEASE_COMPANY_ADDRESS;
    public static final String POWER_COMPANY_ADDRESS;
    public static final String USER_ADDRESS;


    static {
        Properties properties = new Properties();
        try {
            properties.load(new BufferedReader(new InputStreamReader(new FileInputStream("conf.properties"))));
            WEBASE_URL = properties.getProperty("WeBASE_URL");
            CONTRACT_NAME = properties.getProperty("contract_CompPowerLease_name");
            CONTRACT_ABI = properties.getProperty("contract_CompPowerLease_ABI");
            CONTRACT_ADDRESS = properties.getProperty("contract_CompPowerLease_address");
            CARBON_CONTRACT_NAME = properties.getProperty("contract_CarbonCredit_name", "CarbonCredit");
            CARBON_CONTRACT_ABI = properties.getProperty("contract_CarbonCredit_ABI",
                    "[{\"inputs\":[],\"stateMutability\":\"nonpayable\",\"type\":\"constructor\"}," +
                    "{\"inputs\":[],\"name\":\"get_goodsInfo\",\"outputs\":[{\"components\":[{\"internalType\":\"string\",\"name\":\"id\",\"type\":\"string\"},{\"internalType\":\"string\",\"name\":\"name\",\"type\":\"string\"},{\"internalType\":\"uint256\",\"name\":\"price\",\"type\":\"uint256\"},{\"internalType\":\"uint256\",\"name\":\"count\",\"type\":\"uint256\"},{\"internalType\":\"bool\",\"name\":\"effectivity\",\"type\":\"bool\"}],\"internalType\":\"struct good[]\",\"name\":\"\",\"type\":\"tuple[]\"}],\"stateMutability\":\"view\",\"type\":\"function\"}," +
                    "{\"inputs\":[{\"internalType\":\"string\",\"name\":\"_id\",\"type\":\"string\"},{\"internalType\":\"string\",\"name\":\"_name\",\"type\":\"string\"},{\"internalType\":\"uint256\",\"name\":\"_prize\",\"type\":\"uint256\"},{\"internalType\":\"uint256\",\"name\":\"_count\",\"type\":\"uint256\"}],\"name\":\"set_newGood\",\"outputs\":[],\"stateMutability\":\"nonpayable\",\"type\":\"function\"}," +
                    "{\"inputs\":[{\"internalType\":\"string\",\"name\":\"_id\",\"type\":\"string\"},{\"internalType\":\"uint256\",\"name\":\"_count\",\"type\":\"uint256\"}],\"name\":\"update_good\",\"outputs\":[],\"stateMutability\":\"nonpayable\",\"type\":\"function\"}," +
                    "{\"inputs\":[{\"internalType\":\"string\",\"name\":\"_id\",\"type\":\"string\"},{\"internalType\":\"uint256\",\"name\":\"_count\",\"type\":\"uint256\"}],\"name\":\"delete_good\",\"outputs\":[],\"stateMutability\":\"nonpayable\",\"type\":\"function\"}]");
            CARBON_CONTRACT_ADDRESS = properties.getProperty("contract_CarbonCredit_address", "");
            CARBON_MANAGER_ADDRESS = properties.getProperty("carbon_manager_address", "");

            LEASE_COMPANY_ADDRESS = properties.getProperty("lease_company_address");
            POWER_COMPANY_ADDRESS = properties.getProperty("power_company_address");
            USER_ADDRESS = properties.getProperty("user_address");

        } catch (Exception e) {
            log.error("Properties配置文件读取失败: "+e.getMessage());
            throw new RuntimeException(e);
        }
    }

    /**
     * Http请求
     * @return 返回JSON数组
     *
     * */
    public static String contract_http(String param,String method,String user_address){
        return contract_http_with_meta(param, method, user_address, CONTRACT_NAME, CONTRACT_ADDRESS, CONTRACT_ABI);
    }

    public static String carbon_contract_http(String param, String method, String userAddress) {
        return contract_http_with_meta(param, method, userAddress, CARBON_CONTRACT_NAME, CARBON_CONTRACT_ADDRESS, CARBON_CONTRACT_ABI);
    }

    public static String contract_http_with_meta(
            String param,
            String method,
            String user_address,
            String contractName,
            String contractAddress,
            String contractAbi
    ){
        //参数
        JSONObject obj = JSONUtil.createObj();
        obj.set("contractName",contractName);                         //合约名
        obj.set("contractAddress",contractAddress);                   //合约地址
        obj.set("contractAbi", JSONUtil.parseArray(contractAbi));     //指定合约的ABI,并转换为JSON数组格式
        obj.set("user",user_address);                                  //地址
        obj.set("funcName",method);                                     //指定合约的方法名
        try {
            obj.set("funcParam", JSONUtil.parseArray(param));
        } catch (Exception ignored) {
            obj.set("funcParam", param);
        }

        int status  ;//响应码
        String data;
        try(HttpResponse response = HttpRequest.post(WEBASE_URL)
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(obj)).execute())
        {


            status = response.getStatus();//响应码
            data = response.body();
        }catch (Exception e){
            JSONObject re = JSONUtil.createObj();
            re.set("message","Error");
            log.error("WeBaseAPI请求失败: "+e.getMessage());
            return JSONUtil.toJsonStr(re);
        }



        ChainTxLogUtil.append(contractName, method, user_address, data);
        return data;
    }

    public static boolean isSuccessResponse(String response){
        if (response == null || response.trim().isEmpty()) return false;
        String text = response.trim();
        if ("Success".equalsIgnoreCase(text)) return true;
        try {
            JSONObject obj = JSONUtil.parseObj(text);
            Object statusOK = obj.get("statusOK");
            if (statusOK != null && "true".equalsIgnoreCase(String.valueOf(statusOK))) {
                return true;
            }
            Object message = obj.get("message");
            if (message != null && "Success".equalsIgnoreCase(String.valueOf(message))) {
                return true;
            }
            Object status = obj.get("status");
            if (status != null && "0".equals(String.valueOf(status))) {
                return true;
            }
            Object code = obj.get("code");
            if (code != null && ("200".equals(String.valueOf(code)) || "0".equals(String.valueOf(code)))) {
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static JSONObject extractChainMeta(String response) {
        JSONObject meta = JSONUtil.createObj();
        meta.set("raw", response);
        if (response == null || response.trim().isEmpty()) {
            meta.set("statusOK", false);
            return meta;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(response);
            copyIfPresent(obj, meta, "transactionHash");
            copyIfPresent(obj, meta, "blockHash");
            copyIfPresent(obj, meta, "blockNumber");
            copyIfPresent(obj, meta, "status");
            copyIfPresent(obj, meta, "statusMsg");
            copyIfPresent(obj, meta, "message");
            copyIfPresent(obj, meta, "errorMessage");
            copyIfPresent(obj, meta, "from");
            copyIfPresent(obj, meta, "to");
            copyIfPresent(obj, meta, "gasUsed");
            copyIfPresent(obj, meta, "input");
            copyIfPresent(obj, meta, "output");
            copyIfPresent(obj, meta, "contractAddress");
            meta.set("statusOK", isSuccessResponse(response));
            Object bn = obj.get("blockNumber");
            if (bn != null) {
                meta.set("blockHeight", bn);
            }
            return meta;
        } catch (Exception ignored) {
            meta.set("statusOK", isSuccessResponse(response));
            return meta;
        }
    }

    private static void copyIfPresent(JSONObject from, JSONObject to, String key) {
        Object value = from.get(key);
        if (value != null) {
            to.set(key, value);
        }
    }

}
