package ljl.bilibili.gateway.controller;
import com.aliyuncs.exceptions.ClientException;
import ljl.bilibili.gateway.service.LoginService;
import ljl.bilibili.gateway.util.JwtUtil;
import ljl.bilibili.gateway.util.SendMessage;
import ljl.bilibili.gateway.vo.request.MailLoginRequest;
import ljl.bilibili.gateway.vo.request.PasswordLoginRequest;
import ljl.bilibili.gateway.vo.response.LoginResponse;
import ljl.bilibili.gateway.service.impl.LoginServiceImpl;
import ljl.bilibili.gateway.vo.request.PhoneNumberLoginRequest;
import ljl.bilibili.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpCookie;
import org.springframework.http.ResponseCookie;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.Map;
import static ljl.bilibili.gateway.constant.Constant.*;

@RestController
@RequestMapping("/login")
@CrossOrigin(value = "*")
@Slf4j
public class LoginController {//账户 ，邮箱 ，手机号登录

    @Resource
    LoginService loginService;

    /**
     *登录成功返回放在缓存中的短token和放在http-only-cookie中的长token，失败返回失败响应
     */
    @PostMapping("/passwordLogin")
    public Result<LoginResponse> passwordLogin(@RequestBody PasswordLoginRequest passwordLoginRequest, ServerWebExchange exchange) {
        // PasswordLoginRequest : 账号，密码，验证码
        String sessionId = exchange.getRequest().getCookies().getFirst(SESSIONID).getValue();// 获取sessionId
        Map<String, Object> map = loginService.passwordLogin(passwordLoginRequest,sessionId);
        if (map.size()>0) {// map存了userId,shortJwt,longJwt
            Integer userId = (Integer) map.get(USERIDENTITY) ;
            String shortJwt = (String) map.get(SHORT_TOKEN) ;
            exchange.getResponse().getHeaders().add(SHORT_TOKEN, shortJwt) ;
            String longJwt=(String)map.get(LONG_TOKEN) ;
            ResponseCookie cookie = ResponseCookie.from(LONG_TOKEN, longJwt)
                    .httpOnly(true)
                    .path("/")
                    .maxAge(60 * 30)
                    .build() ;
            exchange.getResponse().addCookie(cookie) ;
            return Result.data(new LoginResponse().setStatus(true).setUserId(userId)) ;
        }
        return Result.data(new LoginResponse().setStatus(false)) ;// 失败响应
    }

    /**
     * 手机号登录 yes
     * @param phoneNumberLoginRequest
     * @param exchange
     * @return
     */
    @PostMapping("/phoneNumberLogin")
    public Result<LoginResponse> phoneNumberLogin(@RequestBody PhoneNumberLoginRequest phoneNumberLoginRequest, ServerWebExchange exchange) {
        Map<String, Object> map = loginService.phoneNumberLogin(phoneNumberLoginRequest);
        if (map != null) {
            Integer userId=(Integer) map.get(USERIDENTITY);
            String shortJwt = (String) map.get(SHORT_TOKEN);// 短jwt
            String longJwt=(String)map.get(LONG_TOKEN);// 长jwt
            // 将短jwt设置到响应头中
            exchange.getResponse().getHeaders().add(SHORT_TOKEN, shortJwt);
            // 将长jwt设置到cookie中
            ResponseCookie cookie = ResponseCookie.from(LONG_TOKEN, longJwt)
                    .httpOnly(true)// 只允许通过HTTP协议访问 ，以增强安全性
                    .path("/")// 存储在cookie中的jwt的生效路径为根路径
                    .maxAge(60 * 30)// 有效时间为30分钟
                    .build();// 都见一个HTTP响应中的Cookie , 用于存储长时间有效的JWT令牌
            exchange.getResponse().addCookie(cookie);
            log.info("手机号登录的id"+userId);
            return Result.data(new LoginResponse().setStatus(true).setUserId(userId));
        }
        return Result.data(new LoginResponse().setStatus(false));
    }


    /**
     * 邮箱登录 yes
     * @param mailLoginRequest
     * @param exchange
     * @return
     */
    @PostMapping("/mailLogin")
    public Result<LoginResponse> mailLogin(@RequestBody MailLoginRequest mailLoginRequest, ServerWebExchange exchange) {
        Map<String, Object> map = loginService.mailLogin(mailLoginRequest);
        if (map != null) {
            Integer userId=(Integer) map.get(USERIDENTITY);
            String shortJwt = (String) map.get(SHORT_TOKEN);
            String longJwt=(String)map.get(LONG_TOKEN);
            exchange.getResponse().getHeaders().add(SHORT_TOKEN, shortJwt);
            ResponseCookie cookie = ResponseCookie.from(LONG_TOKEN, longJwt)
                    .httpOnly(true)
                    .path("/")
                    .maxAge(60 * 30)
                    .build();
            exchange.getResponse().addCookie(cookie);
            log.info("邮箱登录的id"+userId);
            return Result.data(new LoginResponse().setStatus(true).setUserId(userId));
        }
        return Result.data(new LoginResponse().setStatus(false));
    }

    /**
     *刷新token yes
     */
    @PostMapping("/refreshToken")
    public Result<Boolean> refreshToken(ServerWebExchange exchange){
        log.info("刷新token");
        String shortToken= exchange.getRequest().getHeaders().getFirst(SHORT_TOKEN);
        log.info(shortToken);
        String longToken=exchange.getRequest().getCookies().getFirst(LONG_TOKEN).getValue();
        // log.info(longToken);
        exchange.getResponse().getHeaders().set(SHORT_TOKEN, JwtUtil.refreshToken(shortToken,0));
        ResponseCookie cookie = ResponseCookie.from(LONG_TOKEN, JwtUtil.refreshToken(longToken,1))
                .httpOnly(true)
                .path("/")
                .maxAge(LONG_TOKEN_EXPIRATION )
                .build();
        exchange.getResponse().addCookie(cookie);
        return Result.success(true);
    }


    /**
     *获取验证码，并将sessionId返回给客户端，后续刷新验证码时根据sessionId更换redis中验证码值 yes
     */
    @GetMapping("/getCaptcha")
    public Result<String> getCaptcha(ServerWebExchange exchange) throws IOException {
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst(SESSIONID) ;
        Map<String,String> map=  loginService.getCaptcha(cookie);// 根据cookie生成图片验证码，并根据sessionId存入redis中 ；
        if( map.get(SESSIONID)!=null){
            ResponseCookie cookies = ResponseCookie.from(SESSIONID, map.get(SESSIONID))
                    .httpOnly(true)
                    .path("/")
                    .maxAge(60 * 30)
                    .build();
            exchange.getResponse().addCookie(cookies);
        }
       return Result.data(map.get(CAPTCHA_IMAGE));
    }


    /**
     *发送手机验证码 , 并将该验证码保存在redis中，以手机号作为key , 方便之后的登录校验 yes
     */
    @GetMapping("/phoneNumberCaptcha/{phoneNumber}")
    public Result<Boolean> sendPhoneNumberCaptcha(@PathVariable String phoneNumber) throws ClientException {
        return loginService.sendPhoneNumberCaptcha(phoneNumber);
    }


    /**
     * 获取邮箱验证码 ， 根据邮箱号码将验证码存入redis中 yes
     * @param mailNumber
     * @return
     */
    @GetMapping("/mailNumberCaptcha/{mailNumber}")
    public Result<Boolean> sendMailNumberCaptcha(@PathVariable String mailNumber){
        return loginService.sendMailNumberCaptcha(mailNumber);
    }
}
