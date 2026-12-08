package ljl.bilibili.video.controller.audience_reactions.collect;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import ljl.bilibili.entity.video.audience_reactions.collect.CollectGroup;
import ljl.bilibili.util.Result;
import ljl.bilibili.video.service.audience_reactions.collect.CollectService;
import ljl.bilibili.video.service.audience_reactions.collect.impl.CollectServiceImpl;
import ljl.bilibili.video.vo.request.audience_reactions.collect.CollectGroupRequest;
import ljl.bilibili.video.vo.request.audience_reactions.collect.CollectRequest;
import ljl.bilibili.video.vo.response.audience_reactions.collect.CollectGroupResponse;
import ljl.bilibili.video.vo.response.audience_reactions.collect.CollectVideoResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import java.util.List;

@RestController
@Api(tags = "收藏和收藏夹的增删改查")
@RequestMapping("/collect")
@CrossOrigin(value = "*")
@Slf4j
public class CollectController {
    @Resource
    CollectService collectService;

    /**
     * 收藏或者取消收藏
     * 根据type来判断是收藏还是取消收藏
     * yes
     * @param collectRequest
     * @return
     */
    @PostMapping("/collect")
    @ApiOperation("收藏视频")
    public Result<Boolean> collect(@RequestBody List<CollectRequest> collectRequest) {
        log.info("收藏/取消收藏视频");
        log.info(collectRequest.toString());
       return collectService.collect(collectRequest);
    }

    /**
     * 根据userId和videoId来获取视频页面收藏夹
     * yes
     * @param userId
     * @param videoId
     * @return
     */
    @GetMapping("/getVideoToCollectGroup/{userId}/{videoId}")
    @ApiOperation("获取视频页面收藏夹")
    public Result<List<CollectGroupResponse>> getVideoToCollectGroup(@PathVariable Integer userId, @PathVariable Integer videoId){
        log.info("获取视频页面收藏夹") ;
        return collectService.getVideoToCollectGroup(userId,videoId);
    }

    /**
     *  创建或修改收藏夹
     *  yes
     * @param createCollectGroupRequest
     * @return
     */
    @PostMapping("/editCollectGroup")
    @ApiOperation("创建、修改收藏夹")
    public Result<Boolean> editCollectGroup(@RequestBody CollectGroupRequest createCollectGroupRequest) {
        log.info("创建修改收藏夹");
        log.info(createCollectGroupRequest.toString());
        return collectService.editCollectGroup(createCollectGroupRequest);
    }

    /**
     *  删除收藏夹
     *  yes
     * @param createCollectGroupRequest
     * @return
     */
    @PostMapping("/deleteCollectGroup")
    @ApiOperation("删除收藏夹")
    public Result<Boolean> deleteCollectGroup(@RequestBody CollectGroupRequest createCollectGroupRequest) {
        log.info("删除收藏夹");
        log.info(createCollectGroupRequest.toString());
        return collectService.deleteCollectGroup(createCollectGroupRequest);
    }


    /**
     * 根据userId查询收藏夹
     * yes
     * @param userId
     * @return
     */
    @GetMapping("/getCollectGroup/{userId}")
    @ApiOperation("获取首页收藏夹列表")
    public Result<List<CollectGroup>> getCollectGroup(@PathVariable Integer userId) {
        log.info("获取收藏夹列表");
        log.info(userId.toString());
        return collectService.getCollectGroup(userId);
    }

    /**
     *
     * @param collectGroupId
     * @return
     */
    @GetMapping("/getCollectVideo/{collectGroupId}")
    @ApiOperation("获取首页某个收藏夹下的收藏夹视频")
    public Result<List<CollectVideoResponse>> getCollectVideo(@PathVariable Integer collectGroupId) {
        return collectService.getCollectVideo(collectGroupId);
    }
}
