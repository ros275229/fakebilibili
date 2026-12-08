package ljl.bilibili.notice.controller.get_notice;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import ljl.bilibili.notice.service.get_notice.GetNoticeService;
import ljl.bilibili.util.Result;
import ljl.bilibili.notice.vo.response.get_notice.DynamicVideoResponse;
import ljl.bilibili.notice.vo.response.get_notice.LikeNoticeResponse;
import ljl.bilibili.notice.vo.response.get_notice.CommentNoticeResponse;
import ljl.bilibili.notice.vo.response.get_notice.UnReadNoticeCountResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/getNotice")
@Api(tags = "未读点赞数、评论数、回复数的获取，历史点赞、评论消息的获取")
@Slf4j
public class GetNoticeController {
    @Resource
    GetNoticeService getNoticeService;
    @ApiOperation("获取未读评论数、点赞数和回复数（以及三个加起来的未读消息数），获取未读的动态数量")
    @GetMapping("/getNoticeCount/{userId}")
    public Result<UnReadNoticeCountResponse> getNoticeCount(@PathVariable Integer userId) {
        log.info("获取未读评论数、点赞数和回复数（以及三个加起来的未读消息数），获取未读的动态数量");
        return getNoticeService.getNoticeCount(userId);
    }

    /**
     * 获取历史点赞消息 crud yes
     * @param userId
     * @return
     */
    @GetMapping("/getLikeNotice/{userId}")
    @ApiOperation("获取历史点赞消息，包括已读的和未读的")
    public Result<List<LikeNoticeResponse>> getLikeNotice(@PathVariable Integer userId){
        log.info("获取历史点赞消息");
       return getNoticeService.getLikeNotice(userId);
    }

    /**
     * 获取评论信息 yes
     * @param userId
     * @return
     */
    @ApiOperation("获取历史评论消息，包括已读的和未读的")
    @GetMapping("/getCommentNotice/{userId}")
    public Result<List<CommentNoticeResponse>> getCommentNotice(@PathVariable Integer userId){
        log.info("获取历史评论消息，包括已读的和未读的");
        return getNoticeService.getCommentNotice(userId);
    }

    /**
     * 获取首页动态视频 yes
     * @param userId : 用户id
     * @return
     */
    @GetMapping("/getDynamicVideo/{userId}")
    @ApiOperation("获取首页动态视频")
    public Result<List<DynamicVideoResponse>> getDynamicVideo(@PathVariable Integer userId) {
        log.info("获取首页动态视频");
        return getNoticeService.getDynamicVideo(userId);
    }

}
