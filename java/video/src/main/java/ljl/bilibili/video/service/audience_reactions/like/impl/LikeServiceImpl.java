package ljl.bilibili.video.service.audience_reactions.like.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import ljl.bilibili.client.notice.SendNoticeClient;
import ljl.bilibili.entity.video.audience_reactions.like.Like;
import ljl.bilibili.entity.video.video_production.upload.Video;
import ljl.bilibili.entity.video.video_production.upload.VideoData;
import ljl.bilibili.mapper.video.audience_reactions.like.LikeMapper;
import ljl.bilibili.util.Result;
import ljl.bilibili.video.service.audience_reactions.like.LikeService;
import ljl.bilibili.video.vo.request.audience_reactions.like.LikeRequest;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.concurrent.CompletableFuture;
/**
 *点赞
 */
@Service
public class LikeServiceImpl implements LikeService {

    @Resource
    LikeMapper likeMapper;
    @Resource
    SendNoticeClient client;
    /**
     * 对视频或评论的点赞
     * 本方法通过异步方式更新了视频的点赞数据，并发送了点赞通知
     * @param likeRequest 点赞请求对象，包含了点赞相关信息
     * @return 返回一个Result对象，其中包含操作结果（Boolean类型）
     */
    @Override
    public Result<Boolean> like(LikeRequest likeRequest) {
        // 将点赞信息插入数据库
        likeMapper.insert(likeRequest.toEntity());
        // 构建查询条件，用于查询特定视频
        LambdaQueryWrapper<Video> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Video::getId, likeRequest.getVideoId());
        // 使用CompletableFuture进行异步操作，以提高性能
        CompletableFuture<Void> completableFuture = CompletableFuture.runAsync(() -> {
            // 构建查询条件，用于在VideoData表中查询特定视频(有异步调用的话 ， 这个没用) ;
            LambdaQueryWrapper<VideoData> videoDataLambdaQueryWrapper = new LambdaQueryWrapper<>();
            videoDataLambdaQueryWrapper.eq(VideoData::getId, likeRequest.getVideoId());

            // 根据type值在点赞消息消费者中做出 新增或删除 操作
            client.sendLikeNotice(likeRequest.toAddOrDeleteNotice().setType(0));
        });
        // 返回成功操作的结果
        return Result.success(true);
    }

    /**
     * 取消点赞
     * @param likeRequest
     * @return
     */
    @Override
    public Result<Boolean> recallLike(LikeRequest likeRequest) {// 撤销点赞
        LambdaQueryWrapper<Like> wrapper=new LambdaQueryWrapper<>();
        wrapper.eq(Like::getUserId, likeRequest.getUserId());
        wrapper.eq(Like::getVideoId, likeRequest.getVideoId());
        //根据评论id是否为空决定删除评论时的删除细节，因为一个人可以同时在一个视频下发出对视频的评论和对评论的评论，因此需要作出区分
        if(likeRequest.getCommentId()!=null){
            wrapper.eq(Like::getCommentId, likeRequest.getCommentId());
        }else {
            wrapper.isNull(Like::getCommentId);
        }
        client.sendLikeNotice(likeRequest.toAddOrDeleteNotice().setType(1));
        likeMapper.delete(wrapper);
        return Result.success(true);
    }
}
