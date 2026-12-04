package com.example.demo.service;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.core.util.HexUtil;
import com.example.demo.bean.HistoryBean;
import com.example.demo.bean.UserBean;
import com.example.demo.dao.Result;
import com.example.demo.mapper.HistoryOrderMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.util.HttpUtil;
import com.example.demo.util.TokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.bouncycastle.jcajce.provider.digest.Keccak;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class UserServiceImp implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    HistoryOrderMapper historyOrderMapper;
    //BC
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private static final Pattern HEX_40 = Pattern.compile("^0x[0-9a-fA-F]{40}$");
    private static final Pattern HEX_64 = Pattern.compile("^0x[0-9a-fA-F]{64}$");
    private volatile boolean carbonColumnChecked = false;

    private String computeContractUserKey(String idCard18) {
        byte[] src = idCard18.getBytes(StandardCharsets.UTF_8);
        byte[] card18 = new byte[18];
        int copyLen = Math.min(src.length, 18);
        System.arraycopy(src, 0, card18, 0, copyLen);
        // abi.encode(bytes18) -> 32 bytes: value left-aligned, right-padded with zeros
        byte[] abiEncoded = new byte[32];
        System.arraycopy(card18, 0, abiEncoded, 0, 18);
        Keccak.Digest256 digest = new Keccak.Digest256();
        byte[] hashBytes = digest.digest(abiEncoded);
        return "0x" + HexUtil.encodeHexStr(hashBytes);
    }

    private String normalizeAddress40(String addr) {
        if (addr == null) return null;
        String t = addr.trim();
        if (!HEX_40.matcher(t).matches()) return null;
        return t.toLowerCase(Locale.ROOT);
    }

    /**
     * @return 200 (token,type) "登录成功"
     * */
    @Override
    public Result<JSONObject> login(UserBean userBean) {
        if(userBean == null || userBean.getUsername() == null || userBean.getPassword() == null
                || userBean.getUsername().trim().equals("") || userBean.getPassword().trim().equals("")){
            return Result.error_server("账号/密码不能为空");
        }

        String loginKey = userBean.getUsername().trim();
        if (!HEX_64.matcher(loginKey).matches()) {
            return Result.error_server("仅支持bytes32地址登录");
        }
        String normalized64 = loginKey.toLowerCase(Locale.ROOT);
        UserBean dbUser = userMapper.getUserByAddress(normalized64);
        // 兼容历史地址：若库里仍是0x+40地址，则自动降级匹配末40位
        if (dbUser == null && normalized64.startsWith("0x000000000000000000000000")) {
            String maybe40 = "0x" + normalized64.substring(normalized64.length() - 40);
            dbUser = userMapper.getUserByAddress(maybe40);
        }
        if (dbUser == null || dbUser.getPassword() == null) {
            return Result.error_server("账号不存在/密码错误");
        }

        String rawPwd = userBean.getPassword();
        int usernameLen = dbUser.getUsername() == null ? 0 : dbUser.getUsername().length();
        boolean passOk = encoder.matches(rawPwd + usernameLen, dbUser.getPassword())
                || encoder.matches(rawPwd, dbUser.getPassword());
        if(!passOk) {
            return Result.error_server("账号不存在/密码错误");
        }

        //  创建 token
        String token = TokenUtil.createToken(dbUser.getUsername());
        JSONObject obj = JSONUtil.createObj();

        obj.set("token",token);
        obj.set("username", dbUser.getUsername());
        obj.set("user_address", dbUser.getUser_address());
        Integer type = dbUser.getType() == null ? 1 : dbUser.getType();
        switch (type){
            case 2:
                obj.set("userType","provider");
                break;
            case 3:
                obj.set("userType","greenPowerProvider");
                break;
            default:
                obj.set("userType","consumer");
                break;
        }
        return Result.success(obj,"登录成功");
    }

    /**
     *  密码加密 + 身份证加密
     *  密码: + 用户名长度
     *  身份证: + 身份证长度
     *
     *
     * @return 200 token "注册成功"
     * */
    @Override
    public Result<JSONObject>  register(UserBean userBean) {
        ensureCarbonPointsColumn();

        //判断账号/密码是否为空
        if(userBean == null || userBean.getUsername() == null || userBean.getPassword() == null
                || userBean.getUsername().trim().equals("") || userBean.getPassword().trim().equals("")){
            return Result.error_server("账号/密码不能为空");
        }
        if(userMapper.getUser(userBean.getUsername()) != null){
            return Result.error_server("账号已存在");
        }

        if (userBean.getType() == null) {
            userBean.setType(1);//默认为普通用户
        }
        // 页面注册仅允许普通用户；供应商/电力商走 WeBASE 发放与导入流程
        if (userBean.getType() != 1) {
            return Result.error_server("仅支持普通用户注册");
        }

        String rawPassword = userBean.getPassword();
        String rawIdCard = userBean.getIdCardNumber();

        // 先链上注册：数据库使用加密字段，链上保持原始注册信息
        String qualification;
        if (userBean.getType() == 1) {
            if (rawIdCard == null || rawIdCard.trim().length() != 18) {
                return Result.error_server("普通用户身份证号必须是18位");
            }
            qualification = rawIdCard.trim();
        } else {
            // 商家/电力公司以资质字段注册，优先用idCardNumber字段承载
            String q = rawIdCard == null ? "" : rawIdCard.trim();
            if (q.isEmpty()) {
                q = userBean.getPhoneNumber() == null ? "" : userBean.getPhoneNumber().trim();
            }
            if (q.isEmpty()) {
                q = userBean.getUsername() + "_qualification";
            }
            qualification = q;
        }

        String signer = HttpUtil.USER_ADDRESS;
        String contractUserKey = null;
        if (userBean.getType() == 2) {
            signer = (userBean.getUser_address() != null && !userBean.getUser_address().trim().isEmpty())
                    ? userBean.getUser_address().trim()
                    : HttpUtil.LEASE_COMPANY_ADDRESS;
            signer = normalizeAddress40(signer);
            if (signer == null) {
                return Result.error_server("算力供应商账户地址格式错误");
            }
            userBean.setUser_address(signer);
        } else if (userBean.getType() == 3) {
            signer = (userBean.getUser_address() != null && !userBean.getUser_address().trim().isEmpty())
                    ? userBean.getUser_address().trim()
                    : HttpUtil.POWER_COMPANY_ADDRESS;
            signer = normalizeAddress40(signer);
            if (signer == null) {
                return Result.error_server("电力供应商账户地址格式错误");
            }
            userBean.setUser_address(signer);
        } else {
            // 普通用户：注册成功后需要该 key 才能通过 onlyUser(bytes32)
            contractUserKey = computeContractUserKey(qualification);
            userBean.setUser_address(contractUserKey);
        }

        JSONArray chainParams = JSONUtil.createArray();
        chainParams.add(userBean.getUsername());
        chainParams.add(qualification);
        chainParams.add(rawPassword);
        chainParams.add(userBean.getType());
        String chainResp = HttpUtil.contract_http(JSONUtil.toJsonStr(chainParams), "register", signer);
        if (!HttpUtil.isSuccessResponse(chainResp)) {
            String lower = chainResp == null ? "" : chainResp.toLowerCase();
            if (lower.contains("privatekey is null")) {
                return Result.error_contract("链上账户未导入私钥: " + signer);
            }
            return Result.error_contract("链上注册失败: " + chainResp);
        }

        //加密(不使用md5加密,使用BCrypt加密,因为md5不行了)
//        String password_md5 = SecureUtil.md5(userBean.getPassword());
//        userBean.setPassword(password_md5);
        //加密BCrypt
        String encode = encoder.encode(rawPassword + userBean.getUsername().length());
        userBean.setPassword(encode);

        //身份证加密
        if(rawIdCard != null && !rawIdCard.trim().equals("")){
            // 统一使用纯 Java 哈希，避免依赖本地加密库带来的权限问题
            String encode_idCardNumber = DigestUtil.sha256Hex(rawIdCard + userBean.getUsername());
            userBean.setIdCardNumber(encode_idCardNumber);
        }

        if (userBean.getMoney() == null) {
            userBean.setMoney(1000);
        }
        if (userBean.getCarbon_points() == null) {
            userBean.setCarbon_points(0);
        }

        if (userBean.getUser_address() != null && userBean.getUser_address().trim().isEmpty()) {
            userBean.setUser_address(null);
        }

        //数据库添加(密码已加密)
        int rows = userMapper.addUser(userBean);
        if (rows <= 0) {
            return Result.error_server("注册失败");
        }

        //        JSONObject obj = JSONUtil.createObj();
        //        obj.set("username",userBean.getUsername());
        String token = TokenUtil.createToken(userBean.getUsername());
        JSONObject data = JSONUtil.createObj();
        data.set("token", token);
        data.set("username", userBean.getUsername());
        data.set("user_address", userBean.getUser_address());
        data.set("chain", HttpUtil.extractChainMeta(chainResp));
        return Result.success(data,"注册成功");
    }

    /**
     *  未使用
     *
     * */
    @Override
    public Result<JSONObject> getUser(String token) {
        ensureCarbonPointsColumn();
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null || username.trim().isEmpty()) {
            return Result.error_server("用户不存在");
        }

        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }

        JSONObject data = JSONUtil.createObj();
        data.set("username", user.getUsername());
        data.set("phoneNumber", user.getPhoneNumber());
        data.set("money", user.getMoney() == null ? 0 : user.getMoney());
        data.set("carbonPoints", user.getCarbon_points() == null ? 0 : user.getCarbon_points());
        data.set("lastCarbonAwardPoints", user.getLast_carbon_award_points() == null ? 0 : user.getLast_carbon_award_points());
        data.set("lastCarbonAwardAt", user.getLast_carbon_award_at());
        data.set("user_address", user.getUser_address());

        Integer type = user.getType() == null ? 1 : user.getType();
        data.set("type", type);
        switch (type) {
            case 2:
                data.set("userType", "provider");
                break;
            case 3:
                data.set("userType", "greenPowerProvider");
                break;
            default:
                data.set("userType", "consumer");
                break;
        }

        String idCard = user.getIdCardNumber();
        if (idCard != null && !idCard.trim().isEmpty()) {
            int len = idCard.length();
            if (len > 8) {
                data.set("idCardNumber", idCard.substring(0, 4) + "****" + idCard.substring(len - 4));
            } else {
                data.set("idCardNumber", "****");
            }
        } else {
            data.set("idCardNumber", null);
        }
        return Result.success(data, "查询成功");
    }


    /**
     *  未使用
     *  申请算力公司
     * */
    @Override
    public Result applyLeaseCompany(String token) {
        //验证token,并获取用户名
        if(!TokenUtil.checkToken(token)){
            return Result.error_server("token验证失败");
        }
        String username = TokenUtil.getUsernameFromToken(token);
        UserBean user = userMapper.getUser(username);
        if (user == null) {
            return Result.error_server("用户不存在");
        }
        if (user.getType() != null && user.getType() == 2) {
            return Result.success("Success", "当前已是算力公司");
        }
        userMapper.updateType(username, 2);
        return Result.success("Success", "申请成功，已切换为算力公司");
    }

    @Override
    public Result switchRole(String token, int type, String userAddress) {
        if (!TokenUtil.checkToken(token)) {
            return Result.error_server("token验证失败");
        }
        if (type != 1 && type != 2 && type != 3) {
            return Result.error_server("类型错误");
        }
        String username = TokenUtil.getUsernameFromToken(token);
        if (username == null || username.trim().isEmpty()) {
            return Result.error_server("用户不存在");
        }
        int rows = userMapper.updateTypeAndAddress(username, type, userAddress);
        if (rows <= 0) {
            return Result.error_server("更新失败");
        }
        return Result.success("Success", "角色更新成功");
    }

    //充值钱包
    /**
     * @param token 用户的token
     * @param money 充值金额
     *
     * @return 200 "充值成功"
     * */
    @Override
    public Result<String> addMoney(String token, int money) {
        String username  = TokenUtil.getUsernameFromToken(token);
        if(username == null){
            return Result.error_server("token验证失败");
        }


        userMapper.addMoney(username,money);
        return Result.success("Success","充值成功");
    }

    /**
     *
     *
     * 用户的历史记录
     *
     * */
    public Result<String> getHistory(String token){
        String usernameFromToken = TokenUtil.getUsernameFromToken(token);
        if(usernameFromToken == null){
            return Result.error_server("用户不存在 !");
        }

        ArrayList<HistoryBean> histories = historyOrderMapper.selectHistory(usernameFromToken);
        return Result.success(JSONUtil.toJsonStr(histories),"输出完毕");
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

}
