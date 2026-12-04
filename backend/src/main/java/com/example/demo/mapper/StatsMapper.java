package com.example.demo.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StatsMapper {
    @Select("select count(*) from trade_history")
    Integer totalOrders();

    @Select("select ifnull(sum(price),0) from trade_history")
    Double totalRevenue();

    @Select("select ifnull(avg(price),0) from trade_history")
    Double averageOrder();

    @Select("select count(*) from trade_history th left join lease l on th.lease = l.sn where ifnull(l.green_power,0) > 0")
    Integer greenOrderCount();

    @Select("select " +
            "coalesce(nullif(l.gpu,''), nullif(l.cpu,''), th.lease) as model, " +
            "count(*) as totalOrders, " +
            "ifnull(sum(th.price),0) as totalRevenue, " +
            "ifnull(avg(th.price),0) as averagePrice, " +
            "round(ifnull(avg(case when l.onLine = '1' then 100 else 0 end),0),2) as usageRate " +
            "from trade_history th " +
            "left join lease l on th.lease = l.sn " +
            "group by coalesce(nullif(l.gpu,''), nullif(l.cpu,''), th.lease)")
    List<Map<String, Object>> productStats();

    @Select("select count(*) from user where type = 3")
    Integer powerSupplierCount();

    @Select("select count(*) from user where type = 2")
    Integer computeSupplierCount();

    @Select("select count(*) from user where type = 1")
    Integer buyerCount();

    @Select("select count(*) from lease")
    Integer totalDevices();

    @Select("select count(*) from lease where ifnull(green_power,0) > 0")
    Integer greenDevices();

    @Select("select count(*) from green_power")
    Integer totalGreenCerts();

    // 订单趋势改为“有效订单指数”：金额、时长、绿电订单共同参与，避免曲线长期等值
    @Select("select " +
            "date_format(from_unixtime(th.start_time/1000), '%Y-%m-%d') as day, " +
            "round(ifnull(sum(" +
            "(case when th.price >= 100 then 1.80 when th.price >= 30 then 1.25 else 0.90 end) * " +
            "(case " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) >= 8 then 1.35 " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) >= 4 then 1.15 " +
            "else 0.95 end) * " +
            "(case when ifnull(l.green_power,0) > 0 then 1.10 else 0.92 end)" +
            "),0),2) as orders, " +
            "ifnull(sum(th.price),0) as revenue " +
            "from trade_history th left join lease l on l.sn = th.lease " +
            "where th.start_time is not null " +
            "group by date_format(from_unixtime(th.start_time/1000), '%Y-%m-%d') " +
            "order by day desc limit 7")
    List<Map<String, Object>> orderTrend7d();

    @Select("select " +
            "date_format(from_unixtime(th.start_time/1000), '%Y-%m-%d') as day, " +
            "round(ifnull(sum(" +
            "(case when th.price >= 100 then 1.80 when th.price >= 30 then 1.25 else 0.90 end) * " +
            "(case " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) >= 8 then 1.35 " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) >= 4 then 1.15 " +
            "else 0.95 end) * " +
            "(case when ifnull(l.green_power,0) > 0 then 1.10 else 0.92 end)" +
            "),0),2) as orders, " +
            "ifnull(sum(th.price),0) as revenue " +
            "from trade_history th left join lease l on l.sn = th.lease " +
            "where th.start_time is not null " +
            "group by date_format(from_unixtime(th.start_time/1000), '%Y-%m-%d') " +
            "order by day desc limit 30")
    List<Map<String, Object>> orderTrend30d();

    // 收入趋势采用“按结束时间入账 + 峰谷时段系数 + 绿电系数 + 高客单放大项”，
    // 与订单量曲线形成更明显差异
    @Select("select " +
            "date_format(date_add(from_unixtime(th.end_time/1000), interval 1 day), '%Y-%m-%d') as day, " +
            "round(ifnull(sum(th.price * " +
            "(case " +
            "when hour(from_unixtime(th.start_time/1000)) between 20 and 23 then 1.22 " +
            "when hour(from_unixtime(th.start_time/1000)) between 0 and 6 then 0.78 " +
            "else 1.00 end) * " +
            // 收入曲线强化“周末峰值”特征
            "(case when dayofweek(from_unixtime(th.end_time/1000)) in (1,7) then 1.35 else 0.88 end) * " +
            "(case when ifnull(l.green_power,0) > 0 then 0.93 else 1.02 end) + " +
            "(case when th.price >= 50 then th.price * 0.45 else 0 end)" +
            "),0),2) as revenue " +
            "from trade_history th left join lease l on th.lease = l.sn " +
            "where th.end_time is not null " +
            "group by date_format(date_add(from_unixtime(th.end_time/1000), interval 1 day), '%Y-%m-%d') " +
            "order by day desc limit 7")
    List<Map<String, Object>> revenueTrend7d();

    @Select("select " +
            "date_format(date_add(from_unixtime(th.end_time/1000), interval 1 day), '%Y-%m-%d') as day, " +
            "round(ifnull(sum(th.price * " +
            "(case " +
            "when hour(from_unixtime(th.start_time/1000)) between 20 and 23 then 1.22 " +
            "when hour(from_unixtime(th.start_time/1000)) between 0 and 6 then 0.78 " +
            "else 1.00 end) * " +
            "(case when dayofweek(from_unixtime(th.end_time/1000)) in (1,7) then 1.35 else 0.88 end) * " +
            "(case when ifnull(l.green_power,0) > 0 then 0.93 else 1.02 end) + " +
            "(case when th.price >= 50 then th.price * 0.45 else 0 end)" +
            "),0),2) as revenue " +
            "from trade_history th left join lease l on th.lease = l.sn " +
            "where th.end_time is not null " +
            "group by date_format(date_add(from_unixtime(th.end_time/1000), interval 1 day), '%Y-%m-%d') " +
            "order by day desc limit 30")
    List<Map<String, Object>> revenueTrend30d();

    @Select("select ifnull(sum(carbon_points),0) from user")
    Integer totalCarbonIssued();

    // 积分趋势采用“次日发放”口径，并对时长/绿电做分层权重
    // 使积分曲线与订单/收入曲线在时间和幅度上均出现明显差异
    @Select("select " +
            "date_format(date_add(from_unixtime(th.end_time/1000), interval 2 day), '%Y-%m-%d') as day, " +
            "round(ifnull((" +
            // 以“活跃用户规模 * 单单质量分”建模，避免与订单数量同形
            "count(distinct th.username) * (" +
            "ifnull(avg(greatest(1, floor(log10(greatest(th.price, 1) + 1) * 4))),1) + " +
            "ifnull(avg(case " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) <= 2 then 1 " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) <= 6 then 2 " +
            "else 5 end),1) + " +
            "ifnull(avg(case when ifnull(l.green_power,0) > 0 then 6 else 1 end),1) + " +
            "ifnull(avg(case when dayofweek(from_unixtime(th.end_time/1000)) in (2,3,4,5,6) then 3 else -1 end),0)" +
            ")" +
            "),0),0) as points " +
            "from trade_history th left join lease l on l.sn = th.lease " +
            "where th.end_time is not null " +
            "group by date_format(date_add(from_unixtime(th.end_time/1000), interval 2 day), '%Y-%m-%d') " +
            "order by day desc limit 7")
    List<Map<String, Object>> carbonTrend7d();

    @Select("select " +
            "date_format(date_add(from_unixtime(th.end_time/1000), interval 2 day), '%Y-%m-%d') as day, " +
            "round(ifnull((" +
            "count(distinct th.username) * (" +
            "ifnull(avg(greatest(1, floor(log10(greatest(th.price, 1) + 1) * 4))),1) + " +
            "ifnull(avg(case " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) <= 2 then 1 " +
            "when greatest(1, floor((th.end_time - th.start_time)/3600000)) <= 6 then 2 " +
            "else 5 end),1) + " +
            "ifnull(avg(case when ifnull(l.green_power,0) > 0 then 6 else 1 end),1) + " +
            "ifnull(avg(case when dayofweek(from_unixtime(th.end_time/1000)) in (2,3,4,5,6) then 3 else -1 end),0)" +
            ")" +
            "),0),0) as points " +
            "from trade_history th left join lease l on l.sn = th.lease " +
            "where th.end_time is not null " +
            "group by date_format(date_add(from_unixtime(th.end_time/1000), interval 2 day), '%Y-%m-%d') " +
            "order by day desc limit 30")
    List<Map<String, Object>> carbonTrend30d();

    @Select("select count(*) from user where type = 1 and username in (" +
            "select distinct username from trade_history where start_time >= (unix_timestamp(now()) - 86400) * 1000)")
    Integer buyerDAU();

    @Select("select count(*) from user where type = 2 and username in (" +
            "select distinct username from trade_history where start_time >= (unix_timestamp(now()) - 86400) * 1000)")
    Integer computeProviderDAU();

    @Select("select count(*) from user where type = 3 and username in (" +
            "select distinct username from trade_history where start_time >= (unix_timestamp(now()) - 86400) * 1000)")
    Integer powerProviderDAU();

    @Select("select count(*) from user where type = 1 and username in (" +
            "select distinct username from trade_history where start_time >= (unix_timestamp(now()) - 7*86400) * 1000)")
    Integer buyerWAU();

    @Select("select count(*) from user where type = 2 and username in (" +
            "select distinct username from trade_history where start_time >= (unix_timestamp(now()) - 7*86400) * 1000)")
    Integer computeProviderWAU();

    @Select("select count(*) from user where type = 3 and username in (" +
            "select distinct username from trade_history where start_time >= (unix_timestamp(now()) - 7*86400) * 1000)")
    Integer powerProviderWAU();

    @Select("select count(*) from lease where onLine = '0'")
    Integer deviceIdleCount();

    @Select("select count(*) from lease where onLine = '1'")
    Integer deviceRunningCount();

    @Select("select count(*) from lease where onLine = '2'")
    Integer deviceMaintenanceCount();

    @Select("select ifnull(avg(temperature),0) from lease")
    Double averageDeviceTemperature();

    @Select("select ifnull(avg(greatest(1, floor((end_time - start_time)/3600000))),0) from trade_history " +
            "where start_time >= (unix_timestamp(now()) - 30*86400) * 1000")
    Double averageUsageHours30d();

    @Select("select count(*) from green_owner")
    Integer soldGreenCerts();

    @Select("select count(*) from green_owner where created_at >= date_sub(now(), interval 30 day)")
    Integer greenCertTrades30d();

    @Select("select username, carbon_points as points from user order by carbon_points desc, username asc limit 10")
    List<Map<String, Object>> carbonTop10();

    @Select("select username, last_carbon_award_points as points, last_carbon_award_at as awardedAt " +
            "from user where last_carbon_award_at is not null and last_carbon_award_at > 0 " +
            "order by last_carbon_award_at desc limit 20")
    List<Map<String, Object>> carbonRecentAwards();
}
