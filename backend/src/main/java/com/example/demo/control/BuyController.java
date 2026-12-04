package com.example.demo.control;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.demo.bean.PurchaseRequest;
import com.example.demo.dao.Result;
import com.example.demo.service.Buy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
public class BuyController {
    @Autowired
    private Buy buy;

    @CrossOrigin("*")
    @PostMapping("/purchase")
    public Result<JSONObject> purchase(
            @RequestBody PurchaseRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        String sn = StrUtil.firstNonBlank(request.getSn(), request.getDeviceId(), request.getSnCode());
        if (StrUtil.isBlank(sn)) {
            return Result.error_server("sn不能为空");
        }

        JSONObject data = JSONUtil.createObj();
        data.set("orderId", "ORD-" + System.currentTimeMillis());
        data.set("deviceId", sn);
        data.set("sn", sn);
        data.set("status", "processing");
        data.set("createdAt", System.currentTimeMillis());

        String token = StrUtil.isNotBlank(request.getToken()) ? request.getToken() : authorization;
        if (StrUtil.isBlank(token)) {
            return Result.error_server("缺少token，无法下单");
        }

        long endTime = request.getEndTime() == null ? System.currentTimeMillis() + 3600_000L : request.getEndTime();
        Result buyResult = buy.buy(token, sn, endTime, request.getPrice() == null ? 0 : request.getPrice());
        if (buyResult.getCode() != 200) {
            return buyResult;
        }
        data.set("hasToken", true);
        data.set("buyResult", "Success");
        Object buyData = buyResult.getData();
        if (buyData instanceof JSONObject) {
            JSONObject b = (JSONObject) buyData;
            data.set("chain", b.get("chain"));
            data.set("durationSec", b.get("durationSec"));
        }
        return Result.success(data, "购买成功");
    }

    @CrossOrigin("*")
    @PostMapping("/purchase/renew")
    public Result renew(
            @RequestBody PurchaseRequest request,
            @RequestHeader("Authorization") String token
    ) {
        String sn = StrUtil.firstNonBlank(request.getSn(), request.getDeviceId(), request.getSnCode());
        if (StrUtil.isBlank(sn) || request.getEndTime() == null) {
            return Result.error_server("sn和endTime不能为空");
        }
        return buy.xvzhu(token, sn, request.getEndTime(), request.getPrice() == null ? 0 : request.getPrice());
    }

    @CrossOrigin("*")
    @PostMapping("/purchase/end")
    public Result end(
            @RequestBody PurchaseRequest request,
            @RequestHeader("Authorization") String token
    ) {
        String sn = StrUtil.firstNonBlank(request.getSn(), request.getDeviceId(), request.getSnCode());
        if (StrUtil.isBlank(sn)) {
            return Result.error_server("sn不能为空");
        }
        return buy.end(token, sn);
    }

    @CrossOrigin("*")
    @PostMapping("/purchase/end/by-sn")
    public Result endBySn(
            @RequestBody PurchaseRequest request,
            @RequestHeader("Authorization") String token
    ) {
        String sn = StrUtil.firstNonBlank(request.getSn(), request.getDeviceId(), request.getSnCode());
        if (StrUtil.isBlank(sn)) {
            return Result.error_server("sn不能为空");
        }
        return buy.endBySnForProvider(token, sn);
    }

    @CrossOrigin("*")
    @GetMapping("/purchase/current")
    public Result current(@RequestHeader("Authorization") String token) {
        return buy.queryCurrent(token);
    }

    @CrossOrigin("*")
    @GetMapping("/purchase/history")
    public Result history(@RequestHeader("Authorization") String token) {
        return buy.queryHistory(token);
    }

    @CrossOrigin("*")
    @GetMapping("/purchase/current/all")
    public Result currentAll(@RequestHeader("Authorization") String token) {
        return buy.queryCurrentAll(token);
    }

    @CrossOrigin("*")
    @GetMapping("/purchase/history/all")
    public Result historyAll(@RequestHeader("Authorization") String token) {
        return buy.queryHistoryAll(token);
    }
}
