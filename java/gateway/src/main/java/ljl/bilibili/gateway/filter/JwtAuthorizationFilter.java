package ljl.bilibili.gateway.filter;

import io.jsonwebtoken.Claims;
import ljl.bilibili.gateway.constant.Constant;
import ljl.bilibili.gateway.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import java.util.Collections;

import static ljl.bilibili.gateway.constant.Constant.JWT_ROLE;
/**
 *自定义过滤器
 **/
//@Component
@Slf4j
public class JwtAuthorizationFilter implements WebFilter {// 用于处理HTTP请求过滤

    /**
     * ServerWebExchange 是一个Web服务器和客户端之间的请求和响应对象，封装了HTTP请求和响应的细节，包括请求头、请求体、状态码等。
     * 获取请求头 :
     *      HttpHeaders headers = exchange.getRequest().getHeaders()
     * 获取请求体
     *      ServerHttpRequest request = exchange.getRequest();
             * Mono<String> requestBody = request.getBody().map(dataBuffer -> {
             *     byte[] buffer = new byte[dataBuffer.readableByteCount()];
             *     dataBuffer.read(buffer);
             *     DataBufferUtils.release(dataBuffer);
             *     Charset charset = Charset.forName("UTF-8");
             *     return new String(buffer, charset);
             * });
     *
     */

    /**
     *打印请求路径，用自定义请求头隔绝csrf攻击，取出token认证用户与验证权限
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // 获取当前请求的路径
        String path = exchange.getRequest().getURI().getPath();
        //跟踪请求路径 ，排除第三方库 ，API文档 和 API请求
        if (!path.contains("webjars") && !path.contains("swagger") && !path.contains("api")) {
            log.info(exchange.getRequest().getURI().getPath());
        }

//        String jwt = exchange.getRequest().getHeaders().getFirst(Constant.SHORT_TOKEN);
        // 检查自定义请求头是否存在，用于判断请求是否来自可信源
        String aigcBiliBiliHeader = exchange.getRequest().getHeaders().getFirst(Constant.SAFE_REQUEST_HEADER);// 获取请求头
        //如果没有该请求头则是非网站源发起的请求
//        if (aigcBiliBiliHeader == null) {
//            exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
//            return exchange.getResponse().setComplete();
//        } else {
//            log.info("安全");
//        }
        //如果token不为空则设置权限到security上下文中
//        if (jwt != null) {
//            Claims claims = JwtUtil.getClaimsFromToken(jwt);
//            String role = claims.get(JWT_ROLE, String.class);
        // 获取role:user权限
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority(JWT_ROLE + ":" + "user");
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "username",
                "password",
                Collections.singletonList(authority)
        );
        SecurityContext context = new SecurityContextImpl();//SecurityContext : Spring Security的上下文对象，可以设置和获取Authentication认证信息。
        context.setAuthentication(authentication);
        // 将设置好的security上下文应用到后续的请求处理链中
        return chain.filter(exchange)
                .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(context)));
//        }
        //为空则返回401，需要登录
//        else {
//            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
//            return chain.filter(exchange);


//        }
    }
}


