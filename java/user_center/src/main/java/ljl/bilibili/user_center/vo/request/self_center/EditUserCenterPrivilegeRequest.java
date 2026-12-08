package ljl.bilibili.user_center.vo.request.self_center;

import ljl.bilibili.entity.user_center.user_info.Privilege;
import lombok.Data;
import org.springframework.beans.BeanUtils;

@Data
public class EditUserCenterPrivilegeRequest {
    int userId ;// 用户id
    int collectGroup;// 收藏夹
    int remotelyLike;// 点赞列表
    int fansList; // 粉丝列表
    int idolList; // 关注列表
    public Privilege toEntity(){
        Privilege privilege=new Privilege();
        BeanUtils.copyProperties(this,privilege);
        return privilege;
    }
}
