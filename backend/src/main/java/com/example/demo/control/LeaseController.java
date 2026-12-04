package com.example.demo.control;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.example.demo.bean.LeaseBean;
import com.example.demo.dao.Result;
import com.example.demo.service.LeaseService;
import com.example.demo.service.LeaseServiceImp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lease")
public class LeaseController {
    @Autowired
    private LeaseService leaseService;
    @Autowired
    private LeaseServiceImp leaseServiceImp;

    @CrossOrigin("*")
    @PostMapping("/addLease")
    public Result addLease(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody
            LeaseBean leaseBean) {
        return leaseService.addLease(token, leaseBean);
    }

    @CrossOrigin("*")
    @PostMapping("")
    public Result create(
            @RequestHeader("Authorization") String token,
            @RequestBody LeaseBean leaseBean) {
        return leaseService.addLease(token, leaseBean);
    }

    @CrossOrigin("*")
    @GetMapping("")
    public Result queryAll(@RequestHeader("Authorization") String token) {
        return leaseService.queryAllLease(token);
    }

    @CrossOrigin("*")
    @GetMapping("/{sn}")
    public Result queryOne(
            @RequestHeader("Authorization") String token,
            @PathVariable("sn") String sn) {
        return leaseService.queryLease(token, sn);
    }

    @CrossOrigin("*")
    @PutMapping("/{sn}")
    public Result update(
            @RequestHeader("Authorization") String token,
            @PathVariable("sn") String sn,
            @RequestBody JSONObject body) {
        String cpu = body.getStr("cpu");
        String gpu = body.getStr("gpu");
        Integer price = body.getInt("price");
        if (price == null) {
            return Result.error_server("price不能为空");
        }
        return leaseService.updateLease(token, sn, cpu, gpu, price);
    }

    @CrossOrigin("*")
    @PutMapping("/{sn}/status")
    public Result updateStatus(
            @RequestHeader("Authorization") String token,
            @PathVariable("sn") String sn,
            @RequestBody JSONObject body) {
        String onLine = body.getStr("onLine");
        String statusDetail = body.getStr("statusDetail");
        Double temperature = body.getDouble("temperature");
        return leaseService.updateLeaseStatus(token, sn, onLine, statusDetail, temperature);
    }

    @CrossOrigin("*")
    @DeleteMapping("/{sn}")
    public Result delete(
            @RequestHeader("Authorization") String token,
            @PathVariable("sn") String sn) {
        return leaseService.deleteLease(token, sn);
    }

    @CrossOrigin("*")
    @PostMapping("/{sn}/bind-green")
    public Result bindGreen(
            @RequestHeader("Authorization") String token,
            @PathVariable("sn") String sn,
            @RequestBody JSONObject body) {
        String greenId = body.getStr("greenId");
        if (StrUtil.isBlank(greenId)) {
            return Result.error_server("greenId不能为空");
        }
        return leaseServiceImp.addGreen(token, sn, greenId);
    }

    @CrossOrigin("*")
    @PutMapping("/{sn}/green-power")
    public Result updateGreenPower(
            @RequestHeader("Authorization") String token,
            @PathVariable("sn") String sn,
            @RequestBody JSONObject body) {
        Integer greenPower = body.getInt("greenPower");
        String statusDetail = body.getStr("statusDetail");
        return leaseServiceImp.updateGreenPower(token, sn, greenPower, statusDetail);
    }
}
