package ljl.bilibili.user_center.service.self_center;

import ljl.bilibili.entity.user_center.user_info.Privilege;
import ljl.bilibili.user_center.vo.request.self_center.EditUserCenterPrivilegeRequest;
import ljl.bilibili.user_center.vo.response.self_center.PrivilegeResponse;
import ljl.bilibili.user_center.vo.response.self_center.RemotelyLikeVideoResponse;
import ljl.bilibili.user_center.vo.response.self_center.SelfCenterContentResponse;
import ljl.bilibili.user_center.vo.response.self_center.SelfVideoResponse;
import ljl.bilibili.util.Result;

import java.util.List;

public interface SelfCenterService {

    Result<SelfCenterContentResponse> getPersonalCenterContent(Integer selfId, Integer visitedId);


    /**
     * 修改用户个人主页各模块权限开放状态
     * @param editUserCenterPrivilegeRequest
     * @return
     */
    Result<Boolean> editUserPrivilege(EditUserCenterPrivilegeRequest editUserCenterPrivilegeRequest);

    /**
     *
     * @param userId
     * @return
     */
    Result<PrivilegeResponse> getUserPrivilege(Integer userId);
}
