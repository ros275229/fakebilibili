package ljl.bilibili.user_center.vo.request.follow;
import ljl.bilibili.entity.user_center.user_relationships.Follow;
import lombok.Data;
import org.springframework.beans.BeanUtils;

@Data
public class FollowRequest {
    int fansId ;// 粉丝id
    int idolId ;// 偶像id
    public Follow toEntity(){
        Follow follow = new Follow();
        BeanUtils.copyProperties(this,follow);// 实现属性值的深拷贝
        return follow;
    }
}
