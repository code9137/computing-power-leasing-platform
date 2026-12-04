package com.example.demo.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.spec.SecretKeySpec;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class TokenUtil {
    public static final String TOKEN_SECRET = "201495295abcdefghijklmnopqrstuvwx";
    public static final Long TOKEN_EXPIRATION =  1000L *60*60*24*30;
    /**
     * 创建 token, 有效期30天
     *
     * */
    public static String createToken(String username){
        Map<String,Object> map = new HashMap<>();
        map.put("username",username);
        return Jwts.builder()
                .setClaims(map)
                .setExpiration(new Date(System.currentTimeMillis()+TOKEN_EXPIRATION))
                .signWith(Keys.hmacShaKeyFor(TOKEN_SECRET.getBytes()))
                .compact();
    }
    /**
     *  验证token
     * */
    public static boolean checkToken(String token){
        try{
            Claims body = Jwts.parserBuilder()
                    .setSigningKey(Keys.hmacShaKeyFor(TOKEN_SECRET.getBytes()))
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            String o = body.get("username",String.class);
            log.info("验证token 用户名: "+o);
            return true;
        }catch (Exception e){
            log.error(("验证token 失败: "+e.getMessage()));
            return false;
        }
    }


    /**
     *  从Token中获取用户名
     *  当用户名为空格或null时返回null
     * */
    public static String getUsernameFromToken(String token){
        try {
            String username = Jwts.parserBuilder()
                    .setSigningKey(Keys.hmacShaKeyFor(TOKEN_SECRET.getBytes()))
                    .build()
                    .parseClaimsJws(token)
                    .getBody()
                    .get("username", String.class);
            //用户名不能为空格与null
            if(username == null || username.trim().equals(""))return null;
            return username;
        }catch (Exception e){
            log.error("从Token中获取用户名失败: "+e.getMessage());
            return null;
        }
    }
}
