package ljl.bilibili.user_center.controller.follow;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import ljl.bilibili.user_center.service.follow.FollowService;
import ljl.bilibili.user_center.service.follow.impl.FollowServiceImpl;
import ljl.bilibili.user_center.vo.response.follow.IdolOrFansListResponse;
import ljl.bilibili.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ljl.bilibili.user_center.vo.request.follow.FollowRequest;
import javax.annotation.Resource;
import java.util.List;

@RestController
@Api(tags = "关注与取关up主")
@RequestMapping("/follow")
@Slf4j
public class FollowController {
    @Resource
    FollowService flowService;
    @PostMapping("/follow")
    @ApiOperation("关注用到，自己的id和要关注的用户的id")
    public Result<Boolean> follow(@RequestBody FollowRequest followRequest) {
        log.info("关注用户");
        return flowService.follow(followRequest);
    }

    @ApiOperation("取关用到自己的id和要取消关注的用户的id")
    @PostMapping("/recallFollow")
    public Result<Boolean> recallFollow(@RequestBody FollowRequest followRequest) {
        log.info("取关用户");
        return flowService.recallFollow(followRequest);
    }
}
