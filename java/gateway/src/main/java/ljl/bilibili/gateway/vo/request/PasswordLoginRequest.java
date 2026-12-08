package ljl.bilibili.gateway.vo.request;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class PasswordLoginRequest {
    private String userName ;// 账号
    private String password ;// 密码
    private String captcha ;// 验证码
}
