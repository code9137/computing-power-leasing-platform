package com.example.demo.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.hutool.core.util.HexUtil;
import com.example.demo.bean.LeaseBean;
import com.example.demo.bean.RentalBean;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;

import com.example.demo.mapper.HistoryOrderMapper;
import com.example.demo.mapper.LeaseMapper;
import com.example.demo.mapper.RentalMapper;

import com.example.demo.mapper.UserMapper;
import com.example.demo.util.HttpUtil;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.bouncycastle.jcajce.provider.digest.Keccak;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class BuyImp implements Buy{
    private static final Pattern BYTES32_HEX = Pattern.compile("^0x[0-9a-fA-F]{64}$");
    private volatile boolean carbonColumnChecked = false;
    @Autowired
    HistoryOrderMapper historyMapper;
    @Autowired
    RentalMapper rentalMapper;
    @Autowired
    LeaseMapper leaseMapper;
    @Autowired
    UserMapper userMapper;
    @Override
    public Result buy(String token, String SN, Long end_time, int price) {
        String username = TokenUtil.getUsernameFromToken(token);
        if(username == null){
            return Result.error_server("token验证失败");
        }


        //判断用户是否有足够的钱来购买
        //获取用户Bean
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        LeaseBean lease = leaseMapper.selectOne(SN);
        if (lease == null) {
            return Result.error_server("设备SN不存在: " + SN);
        }
        String contractUserKey = user.getUser_address() == null ? "" : user.getUser_address().trim();
        if (!BYTES32_HEX.matcher(contractUserKey).matches()) {
            contractUserKey = tryAutoRegisterChainUser(user);
            if (!BYTES32_HEX.matcher(contractUserKey).matches()) {
                return Result.error_server("用户未绑定有效合约用户键，请重新注册普通用户");
            }
        }
        if(user.getMoney() < price)return Result.error_server("余额不足");
        if (rentalMapper.selectLeaseUse(SN) != null) {
            return Result.error_server("设备已被租用");
        }

        // 合约 lease_machine(string _SN, uint _leaseTime, uint _amount, bytes32 _user)
        // _leaseTime 传租赁时长(秒)，不是结束时间戳
        long nowMs = new Date().getTime();
        long durationSec = 3600;
        if (end_time != null && end_time > nowMs) {
            durationSec = Math.max(1, (end_time - nowMs) / 1000);
        }
        JSONArray params = JSONUtil.createArray();
        params.add(SN);
        params.add(durationSec);
        // 合约内用户余额未初始化，传真实金额会触发 Insufficient balance。
        // 这里链上金额传 0，业务扣费由数据库钱包完成。
        params.add(0);
        params.add(contractUserKey);
        String s = HttpUtil.contract_http(JSONUtil.toJsonStr(params),"lease_machine",HttpUtil.USER_ADDRESS);
        if (!HttpUtil.isSuccessResponse(s) && isOnlyUserInvokeError(s)) {
            String repairedKey = tryAutoRegisterChainUser(user);
            if (BYTES32_HEX.matcher(repairedKey).matches()) {
                params.set(3, repairedKey);
                s = HttpUtil.contract_http(JSONUtil.toJsonStr(params),"lease_machine",HttpUtil.USER_ADDRESS);
            }
        }

        if(HttpUtil.isSuccessResponse(s)){
            //数据库添加交易记录
            long endMs = nowMs + durationSec * 1000;
            historyMapper.addHistory(username,nowMs,endMs,SN,price);
            syncLeaseStatus(SN, "1", "租赁中");
            syncLeaseChainMeta(SN, s);
        }else return Result.error_contract("购买失败: " + s);

        //绑定用户与算力设备
        long finalEndMs = nowMs + durationSec * 1000;
        rentalMapper.addUse(SN,username,nowMs,finalEndMs,price);

        //扣钱
        userMapper.updateMoney(username,user.getMoney()-price);

        JSONObject data = JSONUtil.createObj();
        data.set("sn", SN);
        data.set("durationSec", durationSec);
        data.set("chain", HttpUtil.extractChainMeta(s));
        return Result.success(data,"购买成功");
    }


    //续租
    @Override
    public Result xvzhu(String token, String SN,Long end_time, int price) {
        String username = TokenUtil.getUsernameFromToken(token);
        if(username == null){
            return Result.error_server("token验证失败");
        }

        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        LeaseBean lease = leaseMapper.selectOne(SN);
        if (lease == null) {
            return Result.error_server("设备SN不存在: " + SN);
        }
        String contractUserKey = user.getUser_address() == null ? "" : user.getUser_address().trim();
        if (!BYTES32_HEX.matcher(contractUserKey).matches()) {
            contractUserKey = tryAutoRegisterChainUser(user);
            if (!BYTES32_HEX.matcher(contractUserKey).matches()) {
                return Result.error_server("用户未绑定有效合约用户键，请重新注册普通用户");
            }
        }
        if (price > 0 && user.getMoney() < price) {
            return Result.error_server("余额不足");
        }

        long nowMs = new Date().getTime();
        long durationSec = 3600;
        if (end_time != null && end_time > nowMs) {
            durationSec = Math.max(1, (end_time - nowMs) / 1000);
        }
        JSONArray array = JSONUtil.createArray();
        array.add(SN);                      //SN码
        array.add(durationSec);                    //续租时长(秒)
        array.add(0);                   //链上金额
        array.add(contractUserKey); // string _user
        //上链
        String s = HttpUtil.contract_http(JSONUtil.toJsonStr(array),"lease_renew", HttpUtil.USER_ADDRESS);
        if (!HttpUtil.isSuccessResponse(s) && isOnlyUserInvokeError(s)) {
            String repairedKey = tryAutoRegisterChainUser(user);
            if (BYTES32_HEX.matcher(repairedKey).matches()) {
                array.set(3, repairedKey);
                s = HttpUtil.contract_http(JSONUtil.toJsonStr(array),"lease_renew", HttpUtil.USER_ADDRESS);
            }
        }

        if(HttpUtil.isSuccessResponse(s)){
            long nextEndMs = nowMs + durationSec * 1000;
            int updated = rentalMapper.renewUse(username, SN, nextEndMs, Math.max(price, 0));
            if (updated <= 0) {
                rentalMapper.addUse(SN, username, nowMs, nextEndMs, Math.max(price, 0));
            }
            historyMapper.addHistory(username,nowMs,nextEndMs,SN,price);  //添加历史记录
            if (price > 0) {
                userMapper.updateMoney(username, user.getMoney() - price);
            }
            syncLeaseStatus(SN, "1", "租赁中");
            syncLeaseChainMeta(SN, s);
        } else {
            return Result.error_contract("续租失败: " + s);
        }
        JSONObject data = JSONUtil.createObj();
        data.set("sn", SN);
        data.set("durationSec", durationSec);
        data.set("chain", HttpUtil.extractChainMeta(s));
        return Result.success(data,"续租成功");
    }

    //退订
    @Override
    public Result end(String token, String SN) {
        boolean b = TokenUtil.checkToken(token);
        if (!b){
            return Result.error_server("token验证失败");
        }

        String username = TokenUtil.getUsernameFromToken(token);
        RentalBean rental = rentalMapper.selectLeaseUse(SN);
        if (rental == null || rental.getUsername() == null || !username.equals(rental.getUsername())) {
            return Result.error_server("当前没有可取消的订单");
        }

        int removed = rentalMapper.removeOne(username,SN);
        if (removed <= 0) {
            return Result.error_server("当前没有可取消的订单");
        }
        syncLeaseStatus(SN, "0", "在线可租");

        int points = grantCarbonPoints(username, SN, rental);
        UserBean latest = userMapper.getUser(username);
        JSONObject data = JSONUtil.createObj();
        data.set("sn", SN);
        data.set("awardedCarbonPoints", points);
        data.set("totalCarbonPoints", latest == null || latest.getCarbon_points() == null ? 0 : latest.getCarbon_points());
        return Result.success(data,"结束成功");
    }

    @Override
    public Result endBySnForProvider(String token, String sn) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || (user.getType() != 2 && user.getType() != 3)) {
            return Result.error_server("仅供应端可执行该操作");
        }

        RentalBean rental = rentalMapper.selectLeaseUse(sn);
        String orderUser = rental == null ? null : rental.getUsername();
        int removed = rentalMapper.removeBySn(sn);
        if (removed <= 0) {
            return Result.error_server("当前设备没有进行中的订单");
        }
        syncLeaseStatus(sn, "0", "在线可租");

        int points = 0;
        int totalPoints = 0;
        if (orderUser != null && !orderUser.trim().isEmpty()) {
            points = grantCarbonPoints(orderUser, sn, rental);
            UserBean latest = userMapper.getUser(orderUser);
            totalPoints = latest == null || latest.getCarbon_points() == null ? 0 : latest.getCarbon_points();
        }
        JSONObject data = JSONUtil.createObj();
        data.set("sn", sn);
        data.set("orderUser", orderUser);
        data.set("awardedCarbonPoints", points);
        data.set("orderUserTotalCarbonPoints", totalPoints);
        return Result.success(data, "结算成功");
    }

    @Override
    public Result queryCurrent(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if(username == null){
            return Result.error_server("token验证失败");
        }
        return Result.success(rentalMapper.selectUserRental(username), "查询成功");
    }

    @Override
    public Result queryHistory(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if(username == null){
            return Result.error_server("token验证失败");
        }
        return Result.success(historyMapper.selectHistory(username), "查询成功");
    }

    @Override
    public Result queryCurrentAll(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || (user.getType() != 2 && user.getType() != 3)) {
            return Result.error_server("仅供应端可查看全量订单");
        }
        return Result.success(rentalMapper.selectAllRental(), "查询成功");
    }

    @Override
    public Result queryHistoryAll(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || (user.getType() != 2 && user.getType() != 3)) {
            return Result.error_server("仅供应端可查看全量订单");
        }
        return Result.success(historyMapper.selectAllHistory(), "查询成功");
    }

    private void syncLeaseStatus(String sn, String onLine, String detail) {
        try {
            LeaseBean lease = leaseMapper.selectOne(sn);
            if (lease == null) {
                return;
            }
            lease.setOnLine(onLine);
            lease.setStatusDetail(detail);
            if ("0".equals(onLine)) {
                lease.setTemperature(25.0);
            }
            leaseMapper.updateLease(lease);
        } catch (Exception ignored) {
        }
    }

    private void syncLeaseChainMeta(String sn, String chainResp) {
        try {
            LeaseBean lease = leaseMapper.selectOne(sn);
            if (lease == null) return;
            JSONObject chain = HttpUtil.extractChainMeta(chainResp);
            String txHash = chain.getStr("transactionHash");
            String blockHash = chain.getStr("blockHash");
            if (txHash != null && !txHash.trim().isEmpty()) {
                lease.setLast_update_hash(txHash);
            }
            if (blockHash != null && !blockHash.trim().isEmpty()) {
                lease.setHash(blockHash);
            }
            leaseMapper.updateLease(lease);
        } catch (Exception ignored) {
        }
    }

    private int grantCarbonPoints(String username, String sn, RentalBean rental) {
        try {
            ensureCarbonPointsColumn();
            int price = 0;
            long start = 0L;
            long end = 0L;
            if (rental != null) {
                try {
                    price = Integer.parseInt(String.valueOf(rental.getPrice()));
                } catch (Exception ignored) {
                }
                start = rental.getTime() == null ? 0L : rental.getTime();
                end = rental.getEnd_time() == null ? 0L : rental.getEnd_time();
            }
            long durationHours = Math.max(1L, (end - start) / 3600000L);
            LeaseBean lease = leaseMapper.selectOne(sn);
            int greenBonus = (lease != null && lease.getGreen_power() != null && lease.getGreen_power() > 0) ? 5 : 0;
            int points = Math.max(1, price / 100) + (int) durationHours + greenBonus;
            long now = System.currentTimeMillis();
            userMapper.addCarbonPointsWithRecord(username, points, now);
            return points;
        } catch (Exception ignored) {
            return 0;
        }
    }

    private void ensureCarbonPointsColumn() {
        if (carbonColumnChecked) return;
        synchronized (this) {
            if (carbonColumnChecked) return;
            try {
                if (userMapper.hasCarbonPointsColumn() == 0) {
                    userMapper.addCarbonPointsColumn();
                }
                if (userMapper.hasLastCarbonAwardPointsColumn() == 0) {
                    userMapper.addLastCarbonAwardPointsColumn();
                }
                if (userMapper.hasLastCarbonAwardAtColumn() == 0) {
                    userMapper.addLastCarbonAwardAtColumn();
                }
            } catch (Exception ignored) {
            }
            carbonColumnChecked = true;
        }
    }

    private boolean isOnlyUserInvokeError(String resp) {
        if (resp == null) return false;
        String lower = resp.toLowerCase(Locale.ROOT);
        return lower.contains("only user can invoke this method");
    }

    private String tryAutoRegisterChainUser(UserBean user) {
        if (user == null) return "";
        String qualification = buildQualification18(user);
        if (qualification.length() != 18) return "";

        String userKey = computeContractUserKey(qualification);
        JSONArray reg = JSONUtil.createArray();
        reg.add(user.getUsername());
        reg.add(qualification);
        reg.add("sync_" + user.getUsername());
        reg.add(1);
        String regResp = HttpUtil.contract_http(JSONUtil.toJsonStr(reg), "register", HttpUtil.USER_ADDRESS);
        String lower = regResp == null ? "" : regResp.toLowerCase(Locale.ROOT);
        if (!HttpUtil.isSuccessResponse(regResp)
                && !lower.contains("exist")
                && !lower.contains("already")
                && !lower.contains("duplicate")) {
            return "";
        }
        try {
            userMapper.updateTypeAndAddress(user.getUsername(), 1, userKey);
            user.setUser_address(userKey);
        } catch (Exception ignored) {
        }
        return userKey;
    }

    private String buildQualification18(UserBean user) {
        String idCard = user.getIdCardNumber() == null ? "" : user.getIdCardNumber().trim();
        if (idCard.length() == 18) return idCard;
        String seed = (user.getUsername() == null ? "USER" : user.getUsername())
                .replaceAll("[^0-9A-Za-z]", "")
                .toUpperCase(Locale.ROOT);
        if (seed.isEmpty()) seed = "USER";
        if (seed.length() > 18) return seed.substring(0, 18);
        StringBuilder sb = new StringBuilder(seed);
        while (sb.length() < 18) {
            sb.append('X');
        }
        return sb.toString();
    }

    private String computeContractUserKey(String qualification18) {
        byte[] src = qualification18.getBytes(StandardCharsets.UTF_8);
        byte[] card18 = new byte[18];
        int copyLen = Math.min(src.length, 18);
        System.arraycopy(src, 0, card18, 0, copyLen);
        byte[] abiEncoded = new byte[32];
        System.arraycopy(card18, 0, abiEncoded, 0, 18);
        Keccak.Digest256 digest = new Keccak.Digest256();
        byte[] hashBytes = digest.digest(abiEncoded);
        return "0x" + HexUtil.encodeHexStr(hashBytes);
    }
}
