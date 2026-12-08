package ljl.bilibili.gateway.util;

import io.jsonwebtoken.*;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

import static ljl.bilibili.gateway.constant.Constant.*;
@Slf4j
public class JwtUtil {

    /**
     *生成短jwt令牌  yes
     */
    public static String generateShortToken(Integer userId) {
        return generateToken(userId, SHORT_TOKEN_EXPIRATION);// 30分钟
    }
    /**
     *生成长jwt令牌 yes
     */
    public static String generateLongToken(Integer userId) {
        return generateToken(userId, LONG_TOKEN_EXPIRATION);// 7天
    }

    /**
     *生成jwt令牌 yes
     */
    private static String generateToken(Integer userId, int expirationTime) {
        Map<String, Object> claims = new HashMap<>(1);
        claims.put(JWT_ROLE, JWT_ROLE_NAME) ;// 存储用户角色信息
        claims.put(USERIDENTITY,userId) ;// 存储用户id
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(TOKEN_SUBJECT)// 设置主题
                .setIssuedAt(new Date(System.currentTimeMillis()))// 设置签发时间
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))//设置过期时间
                .signWith(SignatureAlgorithm.HS512, SECRET_KEY)// 设置HS512签名算法 和 密钥(只有自己知道)
                .compact();
    }

    /**
     *从jwt令牌中获取Claims信息
     */
    public static Claims getClaimsFromToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody();
        return claims;
    }

    /**
     *校验jwt令牌是否合法
     */
    public static boolean validateToken(String token) {// 根据是否过期判断
        try {
            Date date = new Date() ;
            Date tokenExpirationTime = Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token).getBody().getExpiration() ;// 获取过期时间
            if(date.getTime()-tokenExpirationTime.getTime()>0){
                return false;
            }
            return true;
        } catch (ExpiredJwtException | SignatureException e) {
            log.info("jwtError");
            return false;
        } catch (JwtException e) {
            log.info("jwtError");
            return false;
        }
    }

    /**
     *刷新token, 根据类型刷新长短token
     */
    public static String refreshToken(String longToken , Integer type) {
        if (validateToken(longToken)) {
            Integer userId = getClaimsFromToken(longToken).get(USERIDENTITY,Integer.class);
            if(type==0){
                return generateShortToken(userId) ;
            }else {
                return generateLongToken(userId) ;
            }
        } else {
            throw new JwtException("Invalid long token");
        }
    }

}
