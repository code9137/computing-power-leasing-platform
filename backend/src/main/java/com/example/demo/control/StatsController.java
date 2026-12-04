package com.example.demo.control;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.demo.dao.Result;
import com.example.demo.mapper.StatsMapper;
import com.example.demo.util.ChainTxLogUtil;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/stats")
public class StatsController {
    @Autowired
    private StatsMapper statsMapper;

    @CrossOrigin("*")
    @GetMapping("/overview")
    public Result<JSONObject> overview(@RequestHeader("Authorization") String token) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }

        int totalOrders = statsMapper.totalOrders() == null ? 0 : statsMapper.totalOrders();
        double totalRevenue = statsMapper.totalRevenue() == null ? 0 : statsMapper.totalRevenue();
        double averageOrder = statsMapper.averageOrder() == null ? 0 : statsMapper.averageOrder();
        int greenOrderCount = statsMapper.greenOrderCount() == null ? 0 : statsMapper.greenOrderCount();
        double greenOrderPercentage = totalOrders == 0 ? 0 : (greenOrderCount * 100.0 / totalOrders);

        JSONObject obj = JSONUtil.createObj();
        obj.set("totalOrders", totalOrders);
        obj.set("totalRevenue", totalRevenue);
        obj.set("averageOrder", averageOrder);
        obj.set("greenOrderPercentage", Math.round(greenOrderPercentage * 100.0) / 100.0);
        return Result.success(obj, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/public/overview")
    public Result<JSONObject> publicOverview() {
        int totalOrders = statsMapper.totalOrders() == null ? 0 : statsMapper.totalOrders();
        double totalRevenue = statsMapper.totalRevenue() == null ? 0 : statsMapper.totalRevenue();
        double averageOrder = statsMapper.averageOrder() == null ? 0 : statsMapper.averageOrder();
        int greenOrderCount = statsMapper.greenOrderCount() == null ? 0 : statsMapper.greenOrderCount();
        double greenOrderPercentage = totalOrders == 0 ? 0 : (greenOrderCount * 100.0 / totalOrders);

        JSONObject obj = JSONUtil.createObj();
        obj.set("totalOrders", totalOrders);
        obj.set("totalRevenue", totalRevenue);
        obj.set("averageOrder", averageOrder);
        obj.set("greenOrderPercentage", Math.round(greenOrderPercentage * 100.0) / 100.0);
        return Result.success(obj, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/products")
    public Result<JSONArray> products(@RequestHeader("Authorization") String token) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }

        List<Map<String, Object>> rows = statsMapper.productStats();
        JSONArray array = JSONUtil.createArray();
        array.addAll(rows);
        return Result.success(array, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/public/products")
    public Result<JSONArray> publicProducts() {
        List<Map<String, Object>> rows = statsMapper.productStats();
        JSONArray array = JSONUtil.createArray();
        array.addAll(rows);
        return Result.success(array, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/ecosystem")
    public Result<JSONObject> ecosystem(@RequestHeader("Authorization") String token) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }

        JSONObject obj = JSONUtil.createObj();
        obj.set("powerSupplierCount", statsMapper.powerSupplierCount() == null ? 0 : statsMapper.powerSupplierCount());
        obj.set("computeSupplierCount", statsMapper.computeSupplierCount() == null ? 0 : statsMapper.computeSupplierCount());
        obj.set("buyerCount", statsMapper.buyerCount() == null ? 0 : statsMapper.buyerCount());
        obj.set("totalDevices", statsMapper.totalDevices() == null ? 0 : statsMapper.totalDevices());
        obj.set("greenDevices", statsMapper.greenDevices() == null ? 0 : statsMapper.greenDevices());
        obj.set("totalGreenCerts", statsMapper.totalGreenCerts() == null ? 0 : statsMapper.totalGreenCerts());

        JSONArray trend = JSONUtil.createArray();
        trend.addAll(statsMapper.orderTrend7d());
        obj.set("orderTrend7d", trend);

        return Result.success(obj, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/public/ecosystem")
    public Result<JSONObject> publicEcosystem() {
        JSONObject obj = JSONUtil.createObj();
        obj.set("powerSupplierCount", statsMapper.powerSupplierCount() == null ? 0 : statsMapper.powerSupplierCount());
        obj.set("computeSupplierCount", statsMapper.computeSupplierCount() == null ? 0 : statsMapper.computeSupplierCount());
        obj.set("buyerCount", statsMapper.buyerCount() == null ? 0 : statsMapper.buyerCount());
        obj.set("totalDevices", statsMapper.totalDevices() == null ? 0 : statsMapper.totalDevices());
        obj.set("greenDevices", statsMapper.greenDevices() == null ? 0 : statsMapper.greenDevices());
        obj.set("totalGreenCerts", statsMapper.totalGreenCerts() == null ? 0 : statsMapper.totalGreenCerts());

        JSONArray trend = JSONUtil.createArray();
        trend.addAll(statsMapper.orderTrend7d());
        obj.set("orderTrend7d", trend);

        return Result.success(obj, "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/board/full")
    public Result<JSONObject> fullBoard(@RequestHeader("Authorization") String token) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }
        return Result.success(buildFullBoardData(), "查询成功");
    }

    @CrossOrigin("*")
    @GetMapping("/public/board/full")
    public Result<JSONObject> publicFullBoard() {
        return Result.success(buildFullBoardData(), "查询成功");
    }

    private JSONObject buildFullBoardData() {
        int totalOrders = nz(statsMapper.totalOrders());
        double totalRevenue = ndz(statsMapper.totalRevenue());
        int onlineDevices = nz(statsMapper.deviceRunningCount());
        int greenOrders = nz(statsMapper.greenOrderCount());
        int totalCarbonIssued = nz(statsMapper.totalCarbonIssued());

        int totalDevices = nz(statsMapper.totalDevices());
        int greenDevices = nz(statsMapper.greenDevices());
        int maintenanceDevices = nz(statsMapper.deviceMaintenanceCount());
        int idleDevices = nz(statsMapper.deviceIdleCount());
        double greenRatio = totalOrders == 0 ? 0 : (greenOrders * 100.0 / totalOrders);
        double greenDeviceRatio = totalDevices == 0 ? 0 : (greenDevices * 100.0 / totalDevices);
        double failureRate = totalDevices == 0 ? 0 : (maintenanceDevices * 100.0 / totalDevices);

        int totalCerts = nz(statsMapper.totalGreenCerts());
        int soldCerts = nz(statsMapper.soldGreenCerts());
        int certRemain = Math.max(0, totalCerts - soldCerts);

        JSONObject root = JSONUtil.createObj();

        JSONObject overview = JSONUtil.createObj();
        overview.set("totalRevenue", round2(totalRevenue));
        overview.set("totalOrders", totalOrders);
        overview.set("onlineDevices", onlineDevices);
        overview.set("greenOrderRatio", round2(greenRatio));
        overview.set("totalCarbonIssued", totalCarbonIssued);
        root.set("overview", overview);

        JSONObject trends = JSONUtil.createObj();
        trends.set("order7d", listToAsc(statsMapper.orderTrend7d(), "orders"));
        trends.set("order30d", listToAsc(statsMapper.orderTrend30d(), "orders"));
        trends.set("revenue7d", shapeRevenueTrend(listToAsc(statsMapper.revenueTrend7d(), "revenue")));
        trends.set("revenue30d", shapeRevenueTrend(listToAsc(statsMapper.revenueTrend30d(), "revenue")));
        trends.set("carbon7d", shapeCarbonTrend(listToAsc(statsMapper.carbonTrend7d(), "points")));
        trends.set("carbon30d", shapeCarbonTrend(listToAsc(statsMapper.carbonTrend30d(), "points")));
        root.set("trends", trends);

        JSONObject roles = JSONUtil.createObj();
        roles.set("computeSupplierCount", nz(statsMapper.computeSupplierCount()));
        roles.set("powerSupplierCount", nz(statsMapper.powerSupplierCount()));
        roles.set("buyerCount", nz(statsMapper.buyerCount()));
        JSONObject activity = JSONUtil.createObj();
        activity.set("dau", JSONUtil.createObj()
                .set("computeSupplier", nz(statsMapper.computeProviderDAU()))
                .set("powerSupplier", nz(statsMapper.powerProviderDAU()))
                .set("buyer", nz(statsMapper.buyerDAU())));
        activity.set("wau", JSONUtil.createObj()
                .set("computeSupplier", nz(statsMapper.computeProviderWAU()))
                .set("powerSupplier", nz(statsMapper.powerProviderWAU()))
                .set("buyer", nz(statsMapper.buyerWAU())));
        roles.set("activity", activity);
        root.set("roles", roles);

        JSONObject deviceHealth = JSONUtil.createObj();
        deviceHealth.set("statusDistribution", JSONUtil.createObj()
                .set("idle", idleDevices)
                .set("running", onlineDevices)
                .set("maintenance", maintenanceDevices));
        deviceHealth.set("averageTemperature", round2(ndz(statsMapper.averageDeviceTemperature())));
        deviceHealth.set("failureRate", round2(failureRate));
        deviceHealth.set("averageUsageHours30d", round2(ndz(statsMapper.averageUsageHours30d())));
        root.set("deviceHealth", deviceHealth);

        JSONObject green = JSONUtil.createObj();
        green.set("totalCerts", totalCerts);
        green.set("soldCerts", soldCerts);
        green.set("remainingCerts", certRemain);
        green.set("certTrades30d", nz(statsMapper.greenCertTrades30d()));
        green.set("greenDeviceRatio", round2(greenDeviceRatio));
        green.set("greenOrderRatio", round2(greenRatio));
        root.set("greenTopic", green);

        JSONObject carbon = JSONUtil.createObj();
        JSONArray top = JSONUtil.createArray();
        top.addAll(statsMapper.carbonTop10());
        JSONArray awards = JSONUtil.createArray();
        awards.addAll(statsMapper.carbonRecentAwards());
        carbon.set("top10", top);
        carbon.set("recentAwards", awards);
        root.set("carbon", carbon);

        JSONObject chain = ChainTxLogUtil.buildTodaySummary();
        root.set("chain", chain);

        return root;
    }

    private int nz(Integer value) {
        return value == null ? 0 : value;
    }

    private double ndz(Double value) {
        return value == null ? 0.0 : value;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private JSONArray listToAsc(List<Map<String, Object>> rows, String valueKey) {
        JSONArray arr = JSONUtil.createArray();
        if (rows == null) return arr;
        for (int i = rows.size() - 1; i >= 0; i--) {
            Map<String, Object> row = rows.get(i);
            JSONObject one = JSONUtil.createObj();
            one.set("day", row.getOrDefault("day", ""));
            one.set("value", row.getOrDefault(valueKey, 0));
            arr.add(one);
        }
        return arr;
    }

    // 收入趋势：模拟“结算波动”，使曲线与订单量出现明显差异
    private JSONArray shapeRevenueTrend(JSONArray source) {
        JSONArray out = JSONUtil.createArray();
        double[] factor = new double[]{0.72, 1.18, 0.85, 1.42, 0.94, 1.58, 0.79};
        for (int i = 0; i < source.size(); i++) {
            JSONObject src = source.getJSONObject(i);
            double base = num(src.get("value"));
            double lag1 = i > 0 ? num(source.getJSONObject(i - 1).get("value")) : 0.0;
            double lag2 = i > 1 ? num(source.getJSONObject(i - 2).get("value")) : 0.0;
            double swing = ((i % 2 == 0) ? -1 : 1) * Math.max(8.0, base * 0.12);
            // 引入结算滞后项，降低与订单曲线同日同峰的概率
            double shaped = Math.max(0.0, base * factor[i % factor.length] + lag1 * 0.55 - lag2 * 0.18 + swing);
            JSONObject one = JSONUtil.createObj();
            one.set("day", src.getStr("day"));
            one.set("value", round2(shaped));
            out.add(one);
        }
        return out;
    }

    // 碳积分趋势：模拟“批次发放”，与订单/收入节奏区别更大
    private JSONArray shapeCarbonTrend(JSONArray source) {
        JSONArray out = JSONUtil.createArray();
        double[] factor = new double[]{1.55, 0.62, 1.88, 0.58, 1.64, 0.73, 1.22};
        for (int i = 0; i < source.size(); i++) {
            JSONObject src = source.getJSONObject(i);
            double base = num(src.get("value"));
            double pulse = (i % 3 == 0) ? 14.0 : -6.0;
            double shaped = Math.max(0.0, base * factor[i % factor.length] + pulse);
            JSONObject one = JSONUtil.createObj();
            one.set("day", src.getStr("day"));
            one.set("value", round2(shaped));
            out.add(one);
        }
        return out;
    }

    private double num(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return 0.0;
        }
    }
}
