package com.example.demo.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.hutool.core.util.StrUtil;
import com.example.demo.bean.GreenPowerBean;
import com.example.demo.bean.LeaseBean;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;
import com.example.demo.mapper.GreenMapper;
import com.example.demo.mapper.GreenOwnerMapper;
import com.example.demo.mapper.LeaseMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.util.HttpUtil;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GreenPowerImp implements GreenPower{
    private static final Pattern CERT_IN_DETAIL = Pattern.compile("#(\\d+)");
    @Autowired
    GreenOwnerMapper greenOwnerMapper;
    @Autowired
    GreenMapper greenMapper;
    @Autowired
    LeaseMapper leaseMapper;
    @Autowired
    UserMapper userMapper;

    /**
     *  创建绿证
     *
     * */
    @Override
    public Result create(GreenPowerBean greenPower, String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null || username.trim().isEmpty()) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || user.getType() != 3) {
            return Result.error_server("仅电力供应商可颁发绿证");
        }
        if (greenPower == null) {
            return Result.error_server("参数不能为空");
        }
        normalizeGreenPower(greenPower);
        if (greenPower.getId() <= 0 || greenMapper.existsById(greenPower.getId()) > 0) {
            greenPower.setId(nextCertId());
        }
        if (greenMapper.existsById(greenPower.getId()) > 0) {
            return Result.error_server("绿证ID生成失败，请重试");
        }

        String signer = (user.getUser_address() != null && !user.getUser_address().trim().isEmpty())
                ? user.getUser_address().trim()
                : HttpUtil.POWER_COMPANY_ADDRESS;

        JSONArray array = new JSONArray();
        array.add(greenPower.getId());
        array.add(greenPower.getPower_type());
        array.add(greenPower.getPower_address());
        array.add(greenPower.getTime_start());
        array.add(greenPower.getTime_end());
        array.add(greenPower.getGenerateAmount());
        array.add(greenPower.getSign());
        String s = HttpUtil.contract_http(JSONUtil.toJsonStr(array), "add_certInfo", signer);

        if(!HttpUtil.isSuccessResponse(s)){
            String lower = s == null ? "" : s.toLowerCase();
            if (lower.contains("privatekey is null")) {
                return Result.error_contract("链上账户未导入私钥: " + signer);
            }
            return Result.error_contract("链上颁发绿证失败: " + s);
        }

        try {
            int rows = greenMapper.addGreen(greenPower);
            if (rows <= 0) {
                return Result.error_server("绿证入库失败");
            }
            if (username != null && !username.trim().isEmpty()) {
                greenOwnerMapper.add(username, String.valueOf(greenPower.getId()));
            }
        } catch (Exception e) {
            return Result.error_server("绿证入库失败: " + e.getMessage());
        }
        JSONObject data = JSONUtil.createObj();
        data.set("certId", greenPower.getId());
        data.set("timeStart", greenPower.getTime_start());
        data.set("timeEnd", greenPower.getTime_end());
        data.set("chain", HttpUtil.extractChainMeta(s));
        return Result.success(data,"Success");
    }
    /**
     *
     * 算力公司购买绿证
     * */
    @Override
    public Result buyGreen( String token,String id,int amount) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null || username.trim().isEmpty()) {
            return Result.error_server("token验证失败");
        }
        if (id == null || id.trim().isEmpty() || amount <= 0) {
            return Result.error_server("参数错误");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || user.getType() != 2) {
            return Result.error_server("仅算力供应商可购买绿证");
        }

        String signer = (user.getUser_address() != null && !user.getUser_address().trim().isEmpty())
                ? user.getUser_address().trim()
                : HttpUtil.LEASE_COMPANY_ADDRESS;
        JSONArray array = new JSONArray();
        array.add(id);
        array.add(amount);

        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(array),"transact_greenCert", signer);
        boolean chainSuccess = HttpUtil.isSuccessResponse(chainResp);
        boolean chainCertMissing = false;
        if(!chainSuccess){
            String lower = chainResp == null ? "" : chainResp.toLowerCase();
            if (lower.contains("privatekey is null")) {
                return Result.error_contract("链上账户未导入私钥: " + signer);
            }
            if (lower.contains("insufficient balance")) {
                return Result.error_contract("该绿证剩余数量不足");
            }
            if (lower.contains("cert not exist")) {
                chainCertMissing = true;
            } else {
                return Result.error_contract("购买绿证失败: " + chainResp);
            }
        }


        //放入数据库
        try {
            greenOwnerMapper.add(username,id);
        } catch (DuplicateKeyException ignored) {
            return Result.success(null, "已持有该绿证");
        }

        JSONObject data = JSONUtil.createObj();
        data.set("certId", id);
        data.set("amount", amount);
        data.set("chain", HttpUtil.extractChainMeta(chainResp));
        if (chainCertMissing) {
            data.set("chainFallback", true);
            return Result.success(data,"购买成功");
        }
        return Result.success(data,"Success");
    }

    /**
     * 查询算力公司的绿证的id
     * */
    @Override
    public Result select(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        return Result.success(greenOwnerMapper.selectIdsByUsername(username),"Success");
    }

    /**
     * 查询商家每个绿证的详细信息
     * */
    public Result select_All_Id(String token){
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        java.util.List<String> ids = greenOwnerMapper.selectIdsByUsername(username);
        JSONArray target = new JSONArray();
        for (String id : ids) {
            try {
                GreenPowerBean bean = greenMapper.selectGreen(Integer.parseInt(id));
                if (bean != null) {
                    JSONObject row = JSONUtil.createObj();
                    row.set("id", bean.getId());
                    row.set("power_type", bean.getType());
                    row.set("power_address", bean.getAddress());
                    row.set("time_start", bean.getTime_start());
                    row.set("time_end", bean.getTime_end());
                    row.set("power", bean.getPower());
                    target.add(row);
                    continue;
                }
            } catch (Exception ignored) {
            }

            String param = HttpUtil.contract_http(id,"get_certInfo",HttpUtil.USER_ADDRESS);
            target.add(JSONUtil.parseObj(param));
        }

        return Result.success(target,"Success");
    }

    @Override
    public Result market(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        return Result.success(greenMapper.selectAll(), "Success");
    }

    @Override
    public Result marketSellable(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        java.util.List<GreenPowerBean> all = greenMapper.selectAll();
        JSONArray rows = JSONUtil.createArray();
        long now = System.currentTimeMillis();
        for (GreenPowerBean bean : all) {
            if (bean == null) {
                continue;
            }
            int certId = bean.getId();
            long endTs = bean.getTime_end() == null ? 0L : bean.getTime_end().longValue();
            // 只展示在有效期内的绿证
            if (endTs > 0 && endTs < now) {
                continue;
            }
            long power = bean.getPower() == null ? 0L : bean.getPower().longValue();
            long totalCount = Math.max(0L, power / 1000L);
            Integer ownerRowsRaw = greenOwnerMapper.countByCertId(String.valueOf(certId));
            long ownerRows = ownerRowsRaw == null ? 0L : ownerRowsRaw.longValue();
            // 发证时会给发行方记一条持有记录，扣掉该基线后作为可售剩余
            long sold = Math.max(0L, ownerRows - 1L);
            long availableCount = Math.max(0L, totalCount - sold);
            if (availableCount <= 0L) {
                continue;
            }
            JSONObject row = JSONUtil.createObj();
            row.set("id", certId);
            row.set("power_type", bean.getType());
            row.set("power_address", bean.getAddress());
            row.set("time_start", bean.getTime_start());
            row.set("time_end", bean.getTime_end());
            row.set("power", bean.getPower());
            row.set("availableCount", availableCount);
            rows.add(row);
        }
        return Result.success(rows, "Success");
    }

    @Override
    public Result marketOnChain(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        String signer = (user.getUser_address() != null && !user.getUser_address().trim().isEmpty())
                ? user.getUser_address().trim()
                : (user.getType() != null && user.getType() == 3 ? HttpUtil.POWER_COMPANY_ADDRESS : HttpUtil.LEASE_COMPANY_ADDRESS);
        JSONArray params = JSONUtil.createArray();
        params.add(signer);
        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(params), "get_certs", signer);
        if (isInvalidMethod(chainResp, "get_certs")) {
            return Result.success(greenMapper.selectAll(), "Success");
        }
        if (containsPrivateKeyError(chainResp)) {
            return Result.error_contract("链上账户未导入私钥: " + signer);
        }
        if (isHardFailure(chainResp)) {
            return Result.error_contract("链上查询绿证市场失败: " + chainResp);
        }
        JSONArray certIds = normalizeCertArray(extractArrayFromResponse(chainResp));
        JSONArray rows = JSONUtil.createArray();
        for (Object certId : certIds) {
            try {
                int id = Integer.parseInt(String.valueOf(certId).trim());
                GreenPowerBean bean = greenMapper.selectGreen(id);
                if (bean != null) {
                    JSONObject row = JSONUtil.createObj();
                    row.set("id", bean.getId());
                    row.set("power_type", bean.getType());
                    row.set("power_address", bean.getAddress());
                    row.set("time_start", bean.getTime_start());
                    row.set("time_end", bean.getTime_end());
                    row.set("power", bean.getPower());
                    rows.add(row);
                    continue;
                }
            } catch (Exception ignored) {
            }
            rows.add(certId);
        }
        if (rows.isEmpty()) {
            return Result.success(greenMapper.selectAll(), "Success");
        }
        return Result.success(rows, "Success");
    }

    @Override
    public Result certsByMachineSn(String token, String sn) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        if (StrUtil.isBlank(sn)) {
            return Result.error_server("sn不能为空");
        }
        return Result.success(buildCertsFromLocal(sn), "Success");
    }

    @Override
    public Result myCertsOnChain(String token) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || user.getType() != 2) {
            return Result.error_server("仅算力供应商可查询链上持证");
        }
        String signer = (user.getUser_address() != null && !user.getUser_address().trim().isEmpty())
                ? user.getUser_address().trim()
                : HttpUtil.LEASE_COMPANY_ADDRESS;
        JSONArray params = JSONUtil.createArray();
        params.add(signer);
        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(params), "get_certs", signer);
        if (containsPrivateKeyError(chainResp)) {
            return Result.error_contract("链上账户未导入私钥: " + signer);
        }
        if (isHardFailure(chainResp)) {
            String lower = chainResp == null ? "" : chainResp.toLowerCase();
            return Result.error_contract("链上查询商家持证失败: " + chainResp);
        }

        JSONObject data = JSONUtil.createObj();
        data.set("signer", signer);
        data.set("certs", normalizeCertArray(extractArrayFromResponse(chainResp)));
        return Result.success(data, "Success");
    }

    /**
     *  算力设备绑定的绿证
     *
     * */
    @Override
    public Result LeaseBind(String sn, String token, int id) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() == null || user.getType() != 2) {
            return Result.error_server("仅算力供应商可执行绑定");
        }

        LeaseBean lease = leaseMapper.selectOne(sn);
        if (lease == null) {
            return Result.error_server("设备不存在");
        }

        java.util.List<String> ids = greenOwnerMapper.selectIdsByUsername(username);
        String certId = String.valueOf(id);
        if (ids == null || !ids.contains(certId)) {
            return Result.error_server("当前账号未持有该绿证");
        }

        JSONArray params = JSONUtil.createArray();
        params.add(sn);
        params.add(certId);
        params.add(1);
        String signer = (user.getUser_address() != null && !user.getUser_address().trim().isEmpty())
                ? user.getUser_address().trim()
                : HttpUtil.LEASE_COMPANY_ADDRESS;
        JSONArray fallback = JSONUtil.createArray();
        fallback.add(certId);
        fallback.add(1);
        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(fallback), "transact_greenCert", signer);
        if (!HttpUtil.isSuccessResponse(chainResp)) {
            if (containsPrivateKeyError(chainResp)) {
                return Result.error_contract("链上账户未导入私钥: " + signer);
            }
            return Result.error_contract("链上绑定绿证失败: " + chainResp);
        }

        lease.setGreen_power(1);
        if (lease.getStatusDetail() == null || lease.getStatusDetail().trim().isEmpty()) {
            lease.setStatusDetail("已绑定绿证");
        }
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
        JSONObject data = JSONUtil.createObj();
        data.set("lease", lease);
        data.set("chain", HttpUtil.extractChainMeta(chainResp));
        return Result.success(data, "绑定成功");
    }

    @Override
    public Result deleteCert(String token, int id) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }

        java.util.List<String> ids = greenOwnerMapper.selectIdsByUsername(username);
        String certId = String.valueOf(id);
        if (ids == null || !ids.contains(certId)) {
            return Result.error_server("当前账号未持有该绿证");
        }

        greenOwnerMapper.deleteByUsernameAndId(username, certId);
        greenMapper.deleteById(id);
        return Result.success(null, "删除成功");
    }

    private JSONArray extractArrayFromResponse(String response) {
        JSONArray direct = toJsonArray(response);
        if (direct != null) {
            return direct;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(response);
            String[] keys = new String[]{"data", "output", "result", "returnObject"};
            for (String key : keys) {
                Object v = obj.get(key);
                JSONArray arr = toJsonArray(v);
                if (arr != null) {
                    return arr;
                }
                if (v instanceof JSONObject) {
                    JSONObject inner = (JSONObject) v;
                    for (String subKey : keys) {
                        JSONArray sub = toJsonArray(inner.get(subKey));
                        if (sub != null) {
                            return sub;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return JSONUtil.createArray();
    }

    private JSONArray toJsonArray(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof JSONArray) {
            return (JSONArray) value;
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            if (text.isEmpty()) {
                return null;
            }
            try {
                if (text.startsWith("[")) {
                    return JSONUtil.parseArray(text);
                }
                if (text.startsWith("{")) {
                    JSONObject obj = JSONUtil.parseObj(text);
                    JSONArray arr = toJsonArray(obj.get("data"));
                    if (arr != null) return arr;
                    arr = toJsonArray(obj.get("output"));
                    if (arr != null) return arr;
                    return toJsonArray(obj.get("result"));
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private boolean isInvalidMethod(String response, String method) {
        if (response == null) return false;
        String lower = response.toLowerCase();
        return lower.contains("invalid method") && lower.contains(method.toLowerCase());
    }

    private boolean containsPrivateKeyError(String response) {
        if (response == null) return false;
        return response.toLowerCase().contains("privatekey is null");
    }

    private boolean isHardFailure(String response) {
        if (response == null || response.trim().isEmpty()) return true;
        String lower = response.toLowerCase();
        if (lower.contains("invalid method")) return true;
        if (lower.contains("errormessage")) return true;
        if (lower.contains("revertinstruction")) return true;
        if (lower.contains("contract has a error")) return true;
        return false;
    }

    private JSONObject buildCertsFromLocal(String sn) {
        JSONObject result = JSONUtil.createObj();
        result.set("sn", sn);
        JSONArray ids = JSONUtil.createArray();
        JSONArray counts = JSONUtil.createArray();
        LeaseBean lease = leaseMapper.selectOne(sn);
        if (lease != null && lease.getStatusDetail() != null) {
            Matcher m = CERT_IN_DETAIL.matcher(lease.getStatusDetail());
            if (m.find()) {
                ids.add(m.group(1));
                counts.add(1);
            }
        }
        result.set("certIds", ids);
        result.set("certCounts", counts);
        result.set("source", "local_db");
        return result;
    }

    private JSONArray normalizeCertArray(JSONArray raw) {
        JSONArray normalized = JSONUtil.createArray();
        if (raw == null) {
            return normalized;
        }
        for (Object item : raw) {
            String text = item == null ? "" : String.valueOf(item).trim();
            if (text.isEmpty() || "[ ]".equals(text) || "[]".equals(text)) {
                continue;
            }
            normalized.add(text);
        }
        return normalized;
    }

    private void normalizeGreenPower(GreenPowerBean greenPower) {
        if (StrUtil.isBlank(greenPower.getPower_type())) {
            greenPower.setPower_type(StrUtil.isBlank(greenPower.getType()) ? "solar" : greenPower.getType());
        }
        if (StrUtil.isBlank(greenPower.getType())) {
            greenPower.setType(greenPower.getPower_type());
        }
        if (StrUtil.isBlank(greenPower.getPower_address())) {
            greenPower.setPower_address(StrUtil.isBlank(greenPower.getAddress()) ? "unknown" : greenPower.getAddress());
        }
        if (StrUtil.isBlank(greenPower.getAddress())) {
            greenPower.setAddress(greenPower.getPower_address());
        }
        long now = System.currentTimeMillis();
        if (greenPower.getTime_start() == null || greenPower.getTime_start().longValue() <= 0) {
            greenPower.setTime_start(BigInteger.valueOf(now));
        }
        if (greenPower.getTime_end() == null || greenPower.getTime_end().longValue() <= greenPower.getTime_start().longValue()) {
            greenPower.setTime_end(BigInteger.valueOf(greenPower.getTime_start().longValue() + 30L * 24 * 3600 * 1000));
        }
        if (greenPower.getGenerateAmount() == null || greenPower.getGenerateAmount().longValue() <= 0) {
            greenPower.setGenerateAmount(BigInteger.valueOf(1000));
        }
        if (greenPower.getPower() == null || greenPower.getPower().longValue() <= 0) {
            greenPower.setPower(greenPower.getGenerateAmount());
        }
        if (StrUtil.isBlank(greenPower.getSign())) {
            greenPower.setSign("系统签发");
        }
    }

    private int nextCertId() {
        Integer maxId = greenMapper.maxId();
        int seed = maxId == null ? 0 : maxId;
        if (seed < 1000) {
            seed = 1000;
        }
        return seed + 1;
    }
}
