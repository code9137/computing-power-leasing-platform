package com.example.demo.control;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.example.demo.bean.GreenPowerBean;
import com.example.demo.dao.Result;
import com.example.demo.service.GreenPower;
import com.example.demo.service.GreenPowerImp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/green")
public class GreenController {
    @Autowired
    private GreenPower greenPower;
    @Autowired
    private GreenPowerImp greenPowerImp;

    @CrossOrigin("*")
    @PostMapping("/cert")
    public Result create(
            @RequestBody GreenPowerBean greenPowerBean,
            @RequestHeader(value = "Authorization", required = false) String token) {
        return greenPower.create(greenPowerBean, token);
    }

    @CrossOrigin("*")
    @PostMapping("/buy")
    public Result buy(
            @RequestHeader("Authorization") String token,
            @RequestParam("id") String id,
            @RequestParam("amount") Integer amount) {
        if (amount == null || amount <= 0 || StrUtil.isBlank(id)) {
            return Result.error_server("参数错误");
        }
        return greenPower.buyGreen(token, id, amount);
    }

    @CrossOrigin("*")
    @GetMapping("/certs")
    public Result select(@RequestHeader("Authorization") String token) {
        return greenPower.select(token);
    }

    @CrossOrigin("*")
    @GetMapping("/certs/detail")
    public Result selectAllDetail(@RequestHeader("Authorization") String token) {
        return greenPowerImp.select_All_Id(token);
    }

    @CrossOrigin("*")
    @GetMapping("/market")
    public Result market(@RequestHeader("Authorization") String token) {
        return greenPower.market(token);
    }

    @CrossOrigin("*")
    @GetMapping("/market/sellable")
    public Result marketSellable(@RequestHeader("Authorization") String token) {
        return greenPower.marketSellable(token);
    }

    @CrossOrigin("*")
    @GetMapping("/market/onchain")
    public Result marketOnChain(@RequestHeader("Authorization") String token) {
        return greenPower.marketOnChain(token);
    }

    @CrossOrigin("*")
    @GetMapping("/certs/onchain/me")
    public Result myCertsOnChain(@RequestHeader("Authorization") String token) {
        return greenPower.myCertsOnChain(token);
    }

    @CrossOrigin("*")
    @GetMapping("/certs/by-sn")
    public Result certsBySn(
            @RequestHeader("Authorization") String token,
            @RequestParam("sn") String sn) {
        return greenPower.certsByMachineSn(token, sn);
    }

    @CrossOrigin("*")
    @PostMapping("/lease-bind")
    public Result leaseBind(
            @RequestHeader("Authorization") String token,
            @RequestBody JSONObject body) {
        String sn = body.getStr("sn");
        Integer greenId = body.getInt("greenId");
        if (StrUtil.isBlank(sn) || greenId == null) {
            return Result.error_server("sn和greenId不能为空");
        }
        return greenPower.LeaseBind(sn, token, greenId);
    }

    @CrossOrigin("*")
    @DeleteMapping("/cert/{id}")
    public Result deleteCert(
            @RequestHeader("Authorization") String token,
            @PathVariable("id") Integer id) {
        if (id == null) {
            return Result.error_server("id不能为空");
        }
        return greenPower.deleteCert(token, id);
    }
}
