package com.example.demo.control;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.demo.bean.LeaseBean;
import com.example.demo.dao.Result;
import com.example.demo.service.LeaseService;
import com.example.demo.service.LeaseServiceImp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
public class SupplyController {
    @Autowired
    private LeaseService leaseService;
    @Autowired
    private LeaseServiceImp leaseServiceImp;

    @CrossOrigin("*")
    @PostMapping("/supply/registerProduct")
    public Result<JSONObject> registerProduct(
            @RequestHeader("Authorization") String token,
            @RequestBody JSONObject body) {
        String snCode = body.getStr("snCode");
        String model = body.getStr("model");
        if (StrUtil.hasBlank(snCode, model)) {
            return Result.error_server("snCode和model不能为空");
        }
        LeaseBean lease = new LeaseBean();
        lease.setSn(snCode);
        lease.setCpu(StrUtil.blankToDefault(body.getStr("performance"), model));
        lease.setGpu(model);
        lease.setMemory(StrUtil.blankToDefault(body.getStr("memory"), "80GB"));
        lease.setPrice(body.getInt("price", 0));
        lease.setOnLine("0");
        lease.setGreen_power(body.getInt("greenDiscount", 0) > 0 ? 1 : 0);
        lease.setStatusDetail("已注册待上架");
        lease.setTemperature(25.0);
        return leaseService.addLease(token, lease);
    }

    @CrossOrigin("*")
    @PostMapping("/supply/confirmBlockchain")
    public Result<JSONObject> confirmBlockchain(
            @RequestHeader("Authorization") String token,
            @RequestBody JSONObject body) {
        String snCode = body.getStr("snCode");
        String greenId = body.getStr("greenId");
        if (StrUtil.hasBlank(snCode, greenId)) {
            return Result.error_server("snCode和greenId不能为空");
        }
        Result bindRes = leaseServiceImp.addGreen(token, snCode, greenId);
        if (bindRes.getCode() != 200) {
            return bindRes;
        }
        JSONObject data = JSONUtil.createObj();
        data.set("snCode", snCode);
        data.set("greenId", greenId);
        data.set("status", "confirmed");
        data.set("blockHeight", System.currentTimeMillis() / 1000);
        return Result.success(data, "链上确权成功");
    }
}
