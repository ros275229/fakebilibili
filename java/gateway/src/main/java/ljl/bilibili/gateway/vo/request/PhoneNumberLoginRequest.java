package ljl.bilibili.gateway.vo.request;

import ljl.bilibili.entity.user_center.user_info.User;
import lombok.Data;
import org.springframework.beans.BeanUtils;

@Data
public class PhoneNumberLoginRequest {
    private String phoneNumber;//手机号
    private String captcha;// 验证码
    public User toEntity(){
        User user = new User();
        BeanUtils.copyProperties(this, user);
        return user;
    }
}
