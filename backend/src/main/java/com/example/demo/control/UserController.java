package com.example.demo.control;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
public class UserController {
    @Autowired
    private UserService userService;


    /**未完成
     *  登录
     *  Post请求
     *  url: /user/login
     *  参数: username,password
     *  返回: 200,{username,token},"登录成功"
     *  错误: 500,null,"账号不存在/密码错误" "账号/密码不能为空"
     * */
    @CrossOrigin("*")
    @PostMapping("/login")
    public JSONObject login(
            @RequestBody
            UserBean userBean
    ){
        Result<JSONObject> result = userService.login(userBean);
        JSONObject response = JSONUtil.createObj();
        response.set("code", result.getCode());
        response.set("data", result.getData());
        response.set("message", result.getMessage());
        if (result.getData() != null) {
            response.set("token", result.getData().get("token"));
        }
        return response;
    }


    /**未完成
     *   注册
     *   POST请求
     *   url: /user/register
     *   参数: username,password
     *   返回: 200,null,"注册成功"
     *   错误: 500,null,"注册失败" "类型错误" "账号/密码不能为空"
     * */
    @CrossOrigin("*")
    @PostMapping("/register")
    public Result register(
            @RequestBody
            JSONObject body
    ){
        String username = body.getStr("username");
        String password = body.getStr("password");

        // 用户注册
        if (StrUtil.isNotBlank(username) && StrUtil.isNotBlank(password)) {
            Integer type = body.getInt("type");
            if (type != null && type != 1) {
                return Result.error_server("仅支持普通用户在页面注册，供应商账号请在WeBASE侧发放");
            }
            UserBean userBean = new UserBean();
            userBean.setUsername(username);
            userBean.setPassword(password);
            userBean.setIdCardNumber(body.getStr("idCardNumber"));
            userBean.setPhoneNumber(body.getStr("phoneNumber"));
            userBean.setType(1);
            userBean.setUser_address(null);
            return userService.register(userBean);
        }

        // 兼容前端供应端“产品注册”误发到 /register 的请求
        String snCode = body.getStr("snCode");
        String model = body.getStr("model");
        if (StrUtil.isNotBlank(snCode) && StrUtil.isNotBlank(model)) {
            JSONObject data = JSONUtil.createObj();
            data.set("snCode", snCode);
            data.set("model", model);
            data.set("memory", body.getStr("memory"));
            data.set("performance", body.getStr("performance"));
            data.set("price", body.getStr("price"));
            data.set("greenDiscount", body.getStr("greenDiscount"));
            data.set("status", "registered");
            return Result.success(data, "算力产品注册成功");
        }

        // 兼容前端供应端“链上确权”误发到 /register 的请求
        String company = body.getStr("company");
        if (StrUtil.isNotBlank(snCode) && StrUtil.isNotBlank(company)) {
            JSONObject data = JSONUtil.createObj();
            data.set("snCode", snCode);
            data.set("company", company);
            data.set("status", "confirmed");
            data.set("blockHeight", System.currentTimeMillis() / 1000);
            return Result.success(data, "链上确权成功");
        }

        return Result.error_server("请求参数不完整");
    }

    /**未完成
     *  申请算力公司
     *
     * */
    @CrossOrigin("*")
    @PostMapping("/user/applyLeaseCompany")
    public Result applyLeaseCompany(
            @RequestHeader("Authorization")
            String token
    ){
        return userService.applyLeaseCompany(token);
    }

    @CrossOrigin("*")
    @PostMapping("/user/switchRole")
    public Result switchRole(
            @RequestHeader("Authorization") String token,
            @RequestBody JSONObject body
    ) {
        Integer type = body.getInt("type");
        if (type == null) {
            return Result.error_server("type不能为空");
        }
        String userAddress = body.getStr("user_address");
        return userService.switchRole(token, type, userAddress);
    }

    @CrossOrigin("*")
    @GetMapping("/user/info")
    public Result<JSONObject> userInfo(
            @RequestHeader("Authorization")
            String token
    ) {
        return userService.getUser(token);
    }
}
