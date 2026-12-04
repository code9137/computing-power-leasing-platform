package com.example.demo.control;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.example.demo.dao.Result;
import com.example.demo.service.CarbonCreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/carbon")
public class CarbonCreditController {
    @Autowired
    private CarbonCreditService carbonCreditService;

    @CrossOrigin("*")
    @GetMapping("/goods")
    public Result goods(@RequestHeader("Authorization") String token) {
        return carbonCreditService.listGoods(token);
    }

    @CrossOrigin("*")
    @PostMapping("/goods")
    public Result addGood(
            @RequestHeader("Authorization") String token,
            @RequestBody JSONObject body
    ) {
        String id = body.getStr("id");
        String name = body.getStr("name");
        Long price = body.getLong("price");
        Long count = body.getLong("count");
        return carbonCreditService.addGood(token, id, name, price, count);
    }

    @CrossOrigin("*")
    @PutMapping("/goods/{id}/stock")
    public Result addStock(
            @RequestHeader("Authorization") String token,
            @PathVariable("id") String id,
            @RequestBody JSONObject body
    ) {
        Long count = body.getLong("count");
        return carbonCreditService.addStock(token, id, count);
    }

    @CrossOrigin("*")
    @DeleteMapping("/goods/{id}")
    public Result deleteStock(
            @RequestHeader("Authorization") String token,
            @PathVariable("id") String id,
            @RequestParam(value = "count", required = false) Long count
    ) {
        if (count == null || count <= 0) {
            count = 1L;
        }
        return carbonCreditService.consumeStock(token, id, count);
    }

    @CrossOrigin("*")
    @PostMapping("/redeem")
    public Result redeem(
            @RequestHeader("Authorization") String token,
            @RequestBody JSONObject body
    ) {
        String id = body.getStr("id");
        Long count = body.getLong("count");
        if (count == null || count <= 0) {
            count = 1L;
        }
        return carbonCreditService.redeem(token, id, count);
    }
}
