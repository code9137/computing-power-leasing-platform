package com.example.demo.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.example.demo.bean.LeaseBean;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;
import com.example.demo.mapper.GreenOwnerMapper;
import com.example.demo.mapper.LeaseMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.util.HttpUtil;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class LeaseServiceImp implements LeaseService{
    private static final Pattern SN_PATTERN = Pattern.compile("^SN[0-9A-Za-z_-]{1,30}$");
    @Autowired
    LeaseMapper leaseMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    GreenOwnerMapper greenOwnerMapper;

    private String resolveLeaseCallerAddress(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username != null) {
            UserBean user = userMapper.getUser(username);
            if (user != null && user.getUser_address() != null && !user.getUser_address().trim().isEmpty()) {
                return user.getUser_address().trim();
            }
        }
        return HttpUtil.LEASE_COMPANY_ADDRESS;
    }


    /** 添加算力设备
    * @param token 前端输入的token
    * @param leaseBean 算力设备
    *
    * @return data: 添加的算力设备sn
    *
    *
    * */
    @Override
    public Result addLease(String token,LeaseBean leaseBean) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }
        if (leaseBean == null || leaseBean.getSn() == null) {
            return Result.error_server("设备SN不能为空");
        }
        String sn = leaseBean.getSn().trim().toUpperCase(Locale.ROOT);
        if (!SN_PATTERN.matcher(sn).matches()) {
            return Result.error_server("设备SN格式不合法，请使用如 SN01、SN02");
        }
        leaseBean.setSn(sn);

        JSONArray array = JSONUtil.createArray();
        array.add(leaseBean.getSn());
        array.add(leaseBean.getCpu());
        array.add(leaseBean.getGpu());
        String signer = resolveLeaseCallerAddress(token);
        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(array),"add_compInfo", signer);
        if (!HttpUtil.isSuccessResponse(chainResp)) {
            String lowerResp = chainResp == null ? "" : chainResp.toLowerCase();
            if (lowerResp.contains("duplicate") || lowerResp.contains("already") || lowerResp.contains("exist")) {
                return Result.error_server("设备SN重复，注册失败");
            }
            if (lowerResp.contains("privatekey is null")) {
                return Result.error_contract("链上账户未导入私钥: " + signer);
            }
            return Result.error_contract("链上添加设备失败: " + chainResp);
        }

        try {
            cn.hutool.json.JSONObject chain = HttpUtil.extractChainMeta(chainResp);
            String txHash = chain == null ? null : chain.getStr("transactionHash");
            String blockHash = chain == null ? null : chain.getStr("blockHash");
            if (txHash != null && !txHash.trim().isEmpty()) {
                leaseBean.setLast_update_hash(txHash);
            }
            if (blockHash != null && !blockHash.trim().isEmpty()) {
                leaseBean.setHash(blockHash);
            }
            if (leaseBean.getGreen_power() == null) {
                leaseBean.setGreen_power(0);
            }
            if (leaseBean.getOnLine() == null) {
                leaseBean.setOnLine("0");
            }
            if (leaseBean.getHash() == null) {
                leaseBean.setHash("");
            }
            if (leaseBean.getLast_update_hash() == null) {
                leaseBean.setLast_update_hash("");
            }
            if (leaseBean.getMemory() == null) {
                leaseBean.setMemory("-");
            }
            if (leaseBean.getTemperature() == null) {
                leaseBean.setTemperature(0.0);
            }
            if (leaseBean.getStatusDetail() == null) {
                leaseBean.setStatusDetail("待机");
            }
            leaseMapper.addLease(leaseBean);
            cn.hutool.json.JSONObject data = JSONUtil.createObj();
            data.set("sn", leaseBean.getSn());
            data.set("chain", HttpUtil.extractChainMeta(chainResp));
            return Result.success(data,"添加成功");
        } catch (DuplicateKeyException e) {
            return Result.error_server("设备SN重复，注册失败");
        } catch (Exception e) {
            return Result.error_server("添加失败: " + e.getMessage());
        }
    }

    @Override
    public Result<String> deleteLease(String token, String lease_sn) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }
        try {
            int count = leaseMapper.deleteLease(lease_sn);
            if (count <= 0) {
                return Result.error_server("设备不存在");
            }
            return Result.success(lease_sn, "删除成功");
        } catch (Exception e) {
            return Result.error_server("删除失败: " + e.getMessage());
        }
    }

    /**
     *  修改算力设备
     * */
    @Override
    public Result updateLease(String token, String SN, String cpu, String gpu, int price) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }

        LeaseBean current = leaseMapper.selectOne(SN);
        if (current == null) {
            return Result.error_server("设备不存在");
        }

        if (cpu != null) {
            current.setCpu(cpu);
        }
        if (gpu != null) {
            current.setGpu(gpu);
        }
        current.setPrice(price);
        if (current.getStatusDetail() == null) {
            current.setStatusDetail("已更新");
        }
        if (current.getMemory() == null) {
            current.setMemory("-");
        }
        if (current.getTemperature() == null) {
            current.setTemperature(0.0);
        }

        try {
            leaseMapper.updateLease(current);
            return Result.success(current, "修改成功（当前合约无设备更新方法，已完成本地更新）");
        } catch (Exception e) {
            return Result.error_server("修改失败: " + e.getMessage());
        }
    }

    /**
     * 查询所有设备
     * */
    @Override
    public Result queryAllLease(String token) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }

        List<LeaseBean> leaseBeans = leaseMapper.selectAll();
        return Result.success(leaseBeans,"查询成功");
    }

    /**
     * 查询单个设备
     * */
    @Override
    public Result queryLease(String token, String lease_id) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }

        LeaseBean leaseBean = leaseMapper.selectOne(lease_id);
        if (leaseBean == null) {
            return Result.error_server("设备不存在");
        }
        return Result.success(leaseBean,"查询成功");
    }

    @Override
    public Result updateLeaseStatus(String token, String sn, String onLine, String statusDetail, Double temperature) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }

        LeaseBean current = leaseMapper.selectOne(sn);
        if (current == null) {
            return Result.error_server("设备不存在");
        }

        if (onLine != null) {
            current.setOnLine(onLine);
        }
        if (statusDetail != null) {
            current.setStatusDetail(statusDetail);
        }
        if (temperature != null) {
            current.setTemperature(temperature);
        }

        try {
            leaseMapper.updateLease(current);
            return Result.success(current, "状态更新成功");
        } catch (Exception e) {
            return Result.error_server("状态更新失败: " + e.getMessage());
        }
    }

    //添加绿证
    public Result addGreen(String token, String lease_id, String green_id) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("用户不存在");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || user.getType() != 2) {
            return Result.error_server("仅算力供应商可绑定绿证");
        }
        LeaseBean current = leaseMapper.selectOne(lease_id);
        if (current == null) {
            return Result.error_server("设备不存在");
        }
        List<String> certIds = greenOwnerMapper.selectIdsByUsername(username);
        if (certIds == null || !certIds.contains(green_id)) {
            return Result.error_server("当前账号未持有该绿证");
        }

        // 当前主合约不包含 addGreenCert，改为使用 transact_greenCert 进行链上凭证交易落链
        // 参数: (certId, amount)
        JSONArray params = JSONUtil.createArray();
        params.add(green_id);
        params.add(1);
        String signer = resolveLeaseCallerAddress(token);
        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(params),"transact_greenCert", signer);
        boolean chainSuccess = HttpUtil.isSuccessResponse(chainResp);
        boolean chainCertMissing = false;
        boolean chainInsufficient = false;
        if (!chainSuccess) {
            String lowerResp = chainResp == null ? "" : chainResp.toLowerCase();
            if (lowerResp.contains("privatekey is null")) {
                return Result.error_contract("链上账户未导入私钥: " + signer);
            }
            // 兼容当前合约与历史本地数据不一致场景：本地有证但链上无此证
            if (lowerResp.contains("cert not exist")) {
                chainCertMissing = true;
            } else if (lowerResp.contains("insufficient balance")) {
                // 当前主合约里绑定复用了 transact_greenCert，会扣减库存。
                // 若商家已持有该证但库存被扣空，允许按本地持证关系完成绑定，避免误报失败。
                chainInsufficient = true;
            } else {
                return Result.error_contract("链上绑定绿证失败(合约交易失败): " + chainResp);
            }
        }

        current.setGreen_power(1);
        current.setStatusDetail("已绑定绿证#" + green_id);
        cn.hutool.json.JSONObject chain = HttpUtil.extractChainMeta(chainResp);
        String txHash = chain == null ? null : chain.getStr("transactionHash");
        String blockHash = chain == null ? null : chain.getStr("blockHash");
        if (txHash != null && !txHash.trim().isEmpty()) {
            current.setLast_update_hash(txHash);
        }
        if (blockHash != null && !blockHash.trim().isEmpty()) {
            current.setHash(blockHash);
        }
        leaseMapper.updateLease(current);
        cn.hutool.json.JSONObject data = JSONUtil.createObj();
        data.set("lease", current);
        data.set("chain", HttpUtil.extractChainMeta(chainResp));
        if (chainCertMissing) {
            data.set("chainFallback", true);
            data.set("chainFallbackReason", "CERT_NOT_EXIST");
        }
        if (chainInsufficient) {
            data.set("chainFallback", true);
            data.set("chainFallbackReason", "INSUFFICIENT_BALANCE");
        }
        return Result.success(data, "绑定成功");
    }

    public Result updateGreenPower(String token, String sn, Integer greenPower, String statusDetail) {
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }
        LeaseBean current = leaseMapper.selectOne(sn);
        if (current == null) {
            return Result.error_server("设备不存在");
        }
        current.setGreen_power(greenPower == null ? 0 : greenPower);
        if (statusDetail != null) {
            current.setStatusDetail(statusDetail);
        }
        leaseMapper.updateLease(current);
        return Result.success(current, "更新成功");
    }
}
