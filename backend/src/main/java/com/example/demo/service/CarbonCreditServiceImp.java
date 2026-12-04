package com.example.demo.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.demo.bean.CarbonGoodBean;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;
import com.example.demo.mapper.UserMapper;
import com.example.demo.util.HttpUtil;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CarbonCreditServiceImp implements CarbonCreditService {
    private static final Pattern TUPLE_PATTERN = Pattern.compile("\\[(.*?)\\]");
    @Autowired
    private UserMapper userMapper;

    @Override
    public Result listGoods(String token) {
        String user = TokenUtil.getUsernameFromToken(token);
        if (user == null) {
            return Result.error_server("token验证失败");
        }
        if (StrUtil.isBlank(HttpUtil.CARBON_CONTRACT_ADDRESS)) {
            return Result.error_server("碳积分合约地址未配置");
        }
        String resp = HttpUtil.carbon_contract_http("[]", "get_goodsInfo", resolveManagerAddress(null));
        if (!isCarbonSuccess(resp) && isHardError(resp)) {
            return Result.error_contract("查询碳积分商品失败: " + resp);
        }
        return Result.success(parseGoods(resp), "Success");
    }

    @Override
    public Result addGood(String token, String id, String name, Long price, Long count) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) return Result.error_server("用户不存在");
        if (user.getType() == null || user.getType() != 2) {
            return Result.error_server("仅算力供应商可操作碳积分商品");
        }
        if (StrUtil.hasBlank(id, name) || price == null || count == null || price < 0 || count < 0) {
            return Result.error_server("参数错误");
        }
        String signer = resolveManagerAddress(user);
        JSONArray params = JSONUtil.createArray();
        params.add(id);
        params.add(name);
        params.add(price);
        params.add(count);
        String resp = invokeWriteWithRetry(user, "set_newGood", params, signer);
        if (!isCarbonSuccess(resp)) {
            if (containsPrivateKeyError(resp)) {
                return Result.error_contract("链上账户未导入私钥: " + signer + "（请在WeBASE导入该地址私钥）");
            }
            if (containsOnlyManagerError(resp)) {
                return Result.error_contract("当前地址不是CarbonCredit合约manager，请使用部署者地址调用");
            }
            return Result.error_contract("新增碳积分商品失败: " + resp);
        }
        JSONObject data = JSONUtil.createObj();
        data.set("id", id);
        data.set("name", name);
        data.set("price", price);
        data.set("count", count);
        data.set("chain", HttpUtil.extractChainMeta(resp));
        return Result.success(data, "新增成功");
    }

    @Override
    public Result addStock(String token, String id, Long count) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) return Result.error_server("用户不存在");
        if (user.getType() == null || user.getType() != 2) {
            return Result.error_server("仅算力供应商可操作碳积分商品");
        }
        if (StrUtil.isBlank(id) || count == null || count <= 0) {
            return Result.error_server("参数错误");
        }
        String signer = resolveManagerAddress(user);
        JSONArray params = JSONUtil.createArray();
        params.add(id);
        params.add(count);
        String resp = invokeWriteWithRetry(user, "update_good", params, signer);
        if (!isCarbonSuccess(resp)) {
            if (containsPrivateKeyError(resp)) {
                return Result.error_contract("链上账户未导入私钥: " + signer + "（请在WeBASE导入该地址私钥）");
            }
            if (containsOnlyManagerError(resp)) {
                return Result.error_contract("当前地址不是CarbonCredit合约manager，请使用部署者地址调用");
            }
            return Result.error_contract("补充库存失败: " + resp);
        }
        JSONObject data = JSONUtil.createObj();
        data.set("id", id);
        data.set("count", count);
        data.set("chain", HttpUtil.extractChainMeta(resp));
        return Result.success(data, "补库存成功");
    }

    @Override
    public Result consumeStock(String token, String id, Long count) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) return Result.error_server("用户不存在");
        if (StrUtil.isBlank(id) || count == null || count <= 0) {
            return Result.error_server("参数错误");
        }
        String signer = resolveManagerAddress(user);
        JSONArray params = JSONUtil.createArray();
        params.add(id);
        params.add(count);
        String resp = invokeWriteWithRetry(user, "delete_good", params, signer);
        if (!isCarbonSuccess(resp)) {
            if (containsPrivateKeyError(resp)) {
                return Result.error_contract("链上账户未导入私钥: " + signer + "（请在WeBASE导入该地址私钥）");
            }
            return Result.error_contract("扣减库存失败: " + resp);
        }
        JSONObject data = JSONUtil.createObj();
        data.set("id", id);
        data.set("count", count);
        data.set("chain", HttpUtil.extractChainMeta(resp));
        return Result.success(data, "扣减成功");
    }

    @Override
    public Result redeem(String token, String id, Long count) {
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null) {
            return Result.error_server("token验证失败");
        }
        UserBean user = userMapper.getUser(username);
        if (user == null) return Result.error_server("用户不存在");
        if (user.getType() == null || user.getType() != 1) {
            return Result.error_server("仅普通用户可兑换积分商品");
        }
        if (StrUtil.isBlank(id) || count == null || count <= 0) {
            return Result.error_server("参数错误");
        }

        // 读取链上商品并校验库存/单价
        Result listRes = listGoods(token);
        if (listRes == null || listRes.getCode() != 200 || !(listRes.getData() instanceof List)) {
            return Result.error_server("获取积分商品失败，暂不可兑换");
        }
        @SuppressWarnings("unchecked")
        List<CarbonGoodBean> goods = (List<CarbonGoodBean>) listRes.getData();
        CarbonGoodBean target = null;
        for (CarbonGoodBean g : goods) {
            if (g != null && StrUtil.equalsIgnoreCase(id, g.getId())) {
                target = g;
                break;
            }
        }
        if (target == null) return Result.error_server("商品不存在");
        long stock = target.getCount();
        long price = target.getPrice();
        if (stock < count) {
            return Result.error_server("库存不足");
        }
        if (price < 0) {
            return Result.error_server("商品单价异常");
        }
        long totalCostLong = price * count;
        if (totalCostLong > Integer.MAX_VALUE) {
            return Result.error_server("兑换积分超出上限");
        }
        int totalCost = (int) totalCostLong;

        // 扣用户积分（先扣，后链上扣库存；链上失败则补回）
        if (userMapper.consumeCarbonPoints(username, totalCost) <= 0) {
            return Result.error_server("积分不足，无法兑换");
        }

        String signer = resolveManagerAddress(user);
        JSONArray params = JSONUtil.createArray();
        params.add(id);
        params.add(count);
        String resp = invokeWriteWithRetry(user, "delete_good", params, signer);
        if (!isCarbonSuccess(resp)) {
            userMapper.addCarbonPoints(username, totalCost);
            if (containsPrivateKeyError(resp)) {
                return Result.error_contract("链上账户未导入私钥: " + signer + "（请在WeBASE导入该地址私钥）");
            }
            if (containsOnlyManagerError(resp)) {
                return Result.error_contract("当前地址不是CarbonCredit合约manager，请使用部署者地址调用");
            }
            return Result.error_contract("兑换失败: " + resp);
        }

        UserBean latest = userMapper.getUser(username);
        JSONObject data = JSONUtil.createObj();
        data.set("id", id);
        data.set("count", count);
        data.set("unitPrice", price);
        data.set("totalCost", totalCost);
        data.set("remainCarbonPoints", latest == null || latest.getCarbon_points() == null ? 0 : latest.getCarbon_points());
        data.set("chain", HttpUtil.extractChainMeta(resp));
        return Result.success(data, "兑换成功");
    }

    private String resolveManagerAddress(UserBean user) {
        if (StrUtil.isNotBlank(HttpUtil.CARBON_MANAGER_ADDRESS)) {
            return HttpUtil.CARBON_MANAGER_ADDRESS.trim();
        }
        if (user != null && StrUtil.isNotBlank(user.getUser_address())) {
            return user.getUser_address().trim();
        }
        if (StrUtil.isNotBlank(HttpUtil.LEASE_COMPANY_ADDRESS)) {
            return HttpUtil.LEASE_COMPANY_ADDRESS.trim();
        }
        return HttpUtil.USER_ADDRESS;
    }

    private List<CarbonGoodBean> parseGoods(String resp) {
        List<CarbonGoodBean> rows = new ArrayList<>();
        JSONArray array = extractArray(resp);
        for (Object item : array) {
            List<CarbonGoodBean> fromText = parseGoodsFromText(String.valueOf(item));
            if (!fromText.isEmpty()) {
                rows.addAll(fromText);
                continue;
            }
            if (item instanceof JSONArray) {
                List<CarbonGoodBean> packed = parsePackedGoodsArray((JSONArray) item);
                if (!packed.isEmpty()) {
                    rows.addAll(packed);
                    continue;
                }
            }
            if (item instanceof JSONObject) {
                List<CarbonGoodBean> packed = parsePackedGoodsObject((JSONObject) item);
                if (!packed.isEmpty()) {
                    rows.addAll(packed);
                    continue;
                }
            }
            if (item instanceof Map) {
                JSONObject obj = JSONUtil.parseObj(item);
                List<CarbonGoodBean> packed = parsePackedGoodsObject(obj);
                if (!packed.isEmpty()) {
                    rows.addAll(packed);
                    continue;
                }
            }
            CarbonGoodBean bean = parseGood(item);
            if (bean != null && StrUtil.isNotBlank(bean.getId())) {
                rows.add(bean);
            }
        }
        return rows;
    }

    private CarbonGoodBean parseGood(Object item) {
        if (item == null) return null;
        try {
            if (item instanceof JSONObject) {
                JSONObject o = (JSONObject) item;
                return new CarbonGoodBean(
                        o.getStr("id"),
                        o.getStr("name"),
                        o.getLong("price", 0L),
                        o.getLong("count", 0L),
                        o.getBool("effectivity", true)
                );
            }
            if (item instanceof JSONArray) {
                JSONArray arr = (JSONArray) item;
                if (arr.size() >= 5) {
                    return new CarbonGoodBean(
                            String.valueOf(arr.get(0)),
                            String.valueOf(arr.get(1)),
                            parseLong(arr.get(2)),
                            parseLong(arr.get(3)),
                            Boolean.parseBoolean(String.valueOf(arr.get(4)))
                    );
                }
                return null;
            }
            String text = String.valueOf(item);
            if (text.startsWith("{")) {
                return parseGood(JSONUtil.parseObj(text));
            }
            if (text.startsWith("[")) {
                JSONArray arr = JSONUtil.parseArray(text);
                if (arr.size() >= 5) {
                    return parseGood(arr);
                }
                return null;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private long parseLong(Object o) {
        try {
            return Long.parseLong(String.valueOf(o));
        } catch (Exception e) {
            return 0L;
        }
    }

    private JSONArray extractArray(String resp) {
        try {
            if (resp.trim().startsWith("[")) {
                return JSONUtil.parseArray(resp);
            }
            JSONObject obj = JSONUtil.parseObj(resp);
            Object data = obj.get("data");
            JSONArray arr = toArray(data);
            if (arr != null) return arr;
            return JSONUtil.createArray();
        } catch (Exception ignored) {
            return JSONUtil.createArray();
        }
    }

    private JSONArray toArray(Object v) {
        if (v == null) return null;
        if (v instanceof JSONArray) return (JSONArray) v;
        if (v instanceof String) {
            String s = String.valueOf(v).trim();
            if (s.startsWith("[")) {
                return JSONUtil.parseArray(s);
            }
        }
        return null;
    }

    private boolean isHardError(String resp) {
        if (StrUtil.isBlank(resp)) return true;
        String lower = resp.toLowerCase();
        return lower.contains("errormessage")
                || lower.contains("revertinstruction")
                || lower.contains("privatekey is null")
                || lower.contains("contract has a error");
    }

    private boolean containsPrivateKeyError(String resp) {
        return StrUtil.isNotBlank(resp) && resp.toLowerCase().contains("privatekey is null");
    }

    private boolean containsOnlyManagerError(String resp) {
        if (StrUtil.isBlank(resp)) return false;
        String lower = resp.toLowerCase();
        return lower.contains("only manager can invoke this contract")
                || lower.contains("onlymanager");
    }

    private String invokeWriteWithRetry(UserBean user, String method, JSONArray params, String signer) {
        String resp = HttpUtil.carbon_contract_http(JSONUtil.toJsonStr(params), method, signer);
        if (isCarbonSuccess(resp)) return resp;
        if (!containsPrivateKeyError(resp)) return resp;
        if (user == null || StrUtil.isBlank(user.getUser_address())) return resp;
        String fallback = user.getUser_address().trim();
        if (fallback.equalsIgnoreCase(signer)) return resp;
        return HttpUtil.carbon_contract_http(JSONUtil.toJsonStr(params), method, fallback);
    }

    private boolean isCarbonSuccess(String resp) {
        return HttpUtil.isSuccessResponse(resp) && !isHardError(resp);
    }

    private List<CarbonGoodBean> parsePackedGoodsObject(JSONObject obj) {
        List<CarbonGoodBean> list = new ArrayList<>();
        if (obj == null) return list;
        for (String key : obj.keySet()) {
            String text = String.valueOf(obj.get(key)).trim();
            if (!text.startsWith("[") || !text.endsWith("]")) continue;
            try {
                JSONArray arr = JSONUtil.parseArray(text);
                if (arr.size() >= 5) {
                    CarbonGoodBean bean = new CarbonGoodBean(
                            String.valueOf(arr.get(0)),
                            String.valueOf(arr.get(1)),
                            parseLong(arr.get(2)),
                            parseLong(arr.get(3)),
                            Boolean.parseBoolean(String.valueOf(arr.get(4)))
                    );
                    if (StrUtil.isNotBlank(bean.getId())) {
                        list.add(bean);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return list;
    }

    private List<CarbonGoodBean> parsePackedGoodsArray(JSONArray packedArr) {
        List<CarbonGoodBean> list = new ArrayList<>();
        if (packedArr == null) return list;
        for (Object value : packedArr) {
            if (value == null) continue;
            String text = String.valueOf(value).trim();
            if (!text.startsWith("[") || !text.endsWith("]")) continue;
            try {
                JSONArray arr = JSONUtil.parseArray(text);
                if (arr.size() >= 5) {
                    CarbonGoodBean bean = new CarbonGoodBean(
                            String.valueOf(arr.get(0)),
                            String.valueOf(arr.get(1)),
                            parseLong(arr.get(2)),
                            parseLong(arr.get(3)),
                            Boolean.parseBoolean(String.valueOf(arr.get(4)))
                    );
                    if (StrUtil.isNotBlank(bean.getId())) {
                        list.add(bean);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return list;
    }

    private List<CarbonGoodBean> parseGoodsFromText(String raw) {
        List<CarbonGoodBean> list = new ArrayList<>();
        if (StrUtil.isBlank(raw)) return list;
        String text = raw.replace("\\\"", "\"");
        Matcher matcher = TUPLE_PATTERN.matcher(text);
        while (matcher.find()) {
            String candidate = "[" + matcher.group(1) + "]";
            try {
                JSONArray arr = JSONUtil.parseArray(candidate);
                if (arr.size() >= 5 && arr.get(0) instanceof String && arr.get(1) instanceof String) {
                    CarbonGoodBean bean = new CarbonGoodBean(
                            String.valueOf(arr.get(0)),
                            String.valueOf(arr.get(1)),
                            parseLong(arr.get(2)),
                            parseLong(arr.get(3)),
                            Boolean.parseBoolean(String.valueOf(arr.get(4)))
                    );
                    if (StrUtil.isNotBlank(bean.getId())) {
                        list.add(bean);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return list;
    }
}
