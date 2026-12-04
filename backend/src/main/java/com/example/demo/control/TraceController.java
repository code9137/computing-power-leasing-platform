package com.example.demo.control;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.demo.bean.GreenPowerBean;
import com.example.demo.bean.HistoryBean;
import com.example.demo.bean.LeaseBean;
import com.example.demo.dao.Result;
import com.example.demo.mapper.GreenMapper;
import com.example.demo.mapper.GreenOwnerMapper;
import com.example.demo.mapper.HistoryOrderMapper;
import com.example.demo.mapper.LeaseMapper;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/trace")
public class TraceController {
    @Autowired
    private HistoryOrderMapper historyOrderMapper;
    @Autowired
    private LeaseMapper leaseMapper;
    @Autowired
    private GreenOwnerMapper greenOwnerMapper;
    @Autowired
    private GreenMapper greenMapper;

    @CrossOrigin("*")
    @GetMapping("/order/{orderId}")
    public Result<JSONObject> traceByOrder(
            @RequestHeader("Authorization") String token,
            @PathVariable("orderId") Long orderId
    ) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }

        HistoryBean history = historyOrderMapper.selectById(orderId);
        if (history == null) {
            return Result.error_server("订单不存在");
        }

        LeaseBean lease = leaseMapper.selectOne(history.getSn());
        double power = lease == null || lease.getPower() == null ? 1.0 : Math.max(lease.getPower(), 0.1);
        double hours = Math.max(1.0, (history.getEnd_time() - history.getStart_time()) / 3600000.0);
        double emission = hours * power * 0.7;
        double reduction = hours * power * 0.7 * ((lease != null && lease.getGreen_power() != null && lease.getGreen_power() > 0) ? 0.8 : 0.1);

        String certId = null;
        GreenPowerBean certBean = null;
        List<String> certIds = greenOwnerMapper.selectIdsByUsername(history.getUsername());
        if (certIds != null && !certIds.isEmpty()) {
            certId = certIds.get(0);
            try {
                certBean = greenMapper.selectGreen(Integer.parseInt(certId));
            } catch (Exception ignored) {
            }
        }

        JSONObject traceInfo = JSONUtil.createObj();
        traceInfo.set("orderId", history.getId());
        traceInfo.set("type", (lease != null && lease.getGreen_power() != null && lease.getGreen_power() > 0) ? "绿色电力" : "普通电力");
        traceInfo.set("device", lease == null ? history.getSn() : (lease.getGpu() != null ? lease.getGpu() : lease.getCpu()));
        traceInfo.set("deviceSN", history.getSn());
        traceInfo.set("greenPercentage", (lease != null && lease.getGreen_power() != null && lease.getGreen_power() > 0) ? "100%" : "0%");
        String txHash = lease == null ? "-" : (lease.getLast_update_hash() != null && !lease.getLast_update_hash().trim().isEmpty() ? lease.getLast_update_hash() : "-");
        String blockHash = lease == null ? "-" : (lease.getHash() == null || lease.getHash().trim().isEmpty() ? "-" : lease.getHash());
        traceInfo.set("txHash", txHash);
        traceInfo.set("blockHash", blockHash);
        traceInfo.set("onChainStatus", (lease != null && !"-".equals(txHash)) ? "已上链(已记录交易哈希)" : "已上链(未记录区块回执)");

        JSONObject carbonInfo = JSONUtil.createObj();
        carbonInfo.set("orderId", history.getId());
        carbonInfo.set("device", traceInfo.getStr("device"));
        carbonInfo.set("duration", String.format("%.1f小时", hours));
        carbonInfo.set("emission", String.format("%.2f kg CO2", emission));
        carbonInfo.set("reduction", String.format("%.2f kg CO2", reduction));
        carbonInfo.set("date", history.getStart_time());

        JSONObject certInfo = JSONUtil.createObj();
        certInfo.set("id", certId == null ? String.valueOf(history.getId()) : certId);
        certInfo.set("orderId", history.getId());
        certInfo.set("device", traceInfo.getStr("device"));
        certInfo.set("greenPowerUsage", String.format("%.2f kWh", hours * power));
        certInfo.set("issueDate", certBean == null ? "-" : certBean.getTime_start());
        certInfo.set("expiryDate", certBean == null ? "-" : certBean.getTime_end());
        certInfo.set("txHash", traceInfo.getStr("txHash", "-"));
        certInfo.set("blockHash", traceInfo.getStr("blockHash", "-"));
        certInfo.set("onChainStatus", traceInfo.getStr("onChainStatus", "已上链(未记录区块回执)"));

        JSONObject data = JSONUtil.createObj();
        data.set("traceInfo", traceInfo);
        data.set("carbonInfo", carbonInfo);
        data.set("certInfo", certInfo);
        return Result.success(data, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/order/{orderId}/certificate")
    public Result<JSONObject> certificate(
            @RequestHeader("Authorization") String token,
            @PathVariable("orderId") Long orderId
    ) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }
        HistoryBean history = historyOrderMapper.selectById(orderId);
        if (history == null) {
            return Result.error_server("订单不存在");
        }
        LeaseBean lease = leaseMapper.selectOne(history.getSn());
        String certId = null;
        GreenPowerBean certBean = null;
        List<String> certIds = greenOwnerMapper.selectIdsByUsername(history.getUsername());
        if (certIds != null && !certIds.isEmpty()) {
            certId = certIds.get(0);
            try {
                certBean = greenMapper.selectGreen(Integer.parseInt(certId));
            } catch (Exception ignored) {
            }
        }

        JSONObject payload = JSONUtil.createObj();
        payload.set("certificateId", certId == null ? String.valueOf(history.getId()) : certId);
        payload.set("orderId", history.getId());
        payload.set("username", history.getUsername());
        payload.set("deviceSn", history.getSn());
        payload.set("deviceModel", lease == null ? "-" : (lease.getGpu() != null ? lease.getGpu() : lease.getCpu()));
        payload.set("greenPower", lease != null && lease.getGreen_power() != null && lease.getGreen_power() > 0);
        payload.set("price", history.getPrice());
        payload.set("startTime", history.getStart_time());
        payload.set("endTime", history.getEnd_time());
        payload.set("issueAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        String certTxHash = lease == null ? "-" : (lease.getLast_update_hash() != null && !lease.getLast_update_hash().trim().isEmpty() ? lease.getLast_update_hash() : "-");
        String certBlockHash = lease == null ? "-" : (lease.getHash() == null || lease.getHash().trim().isEmpty() ? "-" : lease.getHash());
        payload.set("txHash", certTxHash);
        payload.set("blockHash", certBlockHash);
        payload.set("onChainStatus", !"-".equals(certTxHash) ? "已上链(已记录交易哈希)" : "已上链(未记录区块回执)");
        if (certBean != null) {
            payload.set("certType", certBean.getType());
            payload.set("certPower", certBean.getPower());
            payload.set("certStart", certBean.getTime_start());
            payload.set("certEnd", certBean.getTime_end());
        }
        return Result.success(payload, "查询成功");
    }
}
