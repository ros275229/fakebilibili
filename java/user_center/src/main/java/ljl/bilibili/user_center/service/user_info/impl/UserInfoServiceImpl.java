package ljl.bilibili.user_center.service.user_info.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.*;
import ljl.bilibili.client.notice.SendNoticeClient;
import ljl.bilibili.entity.user_center.user_info.User;
import ljl.bilibili.entity.user_center.user_relationships.Follow;
import ljl.bilibili.entity.video.video_production.upload.Video;
import ljl.bilibili.entity.video.video_production.upload.VideoData;
import ljl.bilibili.mapper.user_center.user_info.UserMapper;
import ljl.bilibili.mapper.user_center.user_relationships.FollowMapper;
import ljl.bilibili.user_center.mapper.UserCenterServiceMapper;
import ljl.bilibili.user_center.service.user_info.UserInfoService;
import ljl.bilibili.util.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ljl.bilibili.user_center.vo.response.self_center.UserInfoResponse;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import static ljl.bilibili.user_center.constant.Constant.*;

@Service
public class UserInfoServiceImpl implements UserInfoService {

    @Resource
    UserMapper userMapper;
    @Resource
    FollowMapper followMapper;
    @Resource
    MinioClient minioClient;
    @Value("${minio.bucket.name}")
    private String bucketName;
    String filePath="https://labilibili.com/";
    @Resource
    SendNoticeClient sendNoticeClient;
    @Resource
    UserCenterServiceMapper userCenterServiceMapper;

    /**
     * 获取用户信息
     * @param selfId
     * @param visitedId
     * @return
     */
    @Override
    public Result<UserInfoResponse> getUserInfo(Integer selfId,Integer visitedId){
        // 创建关注数和粉丝数wrapper
        MPJLambdaWrapper<User> fansCountWrapper=new MPJLambdaWrapper<>();
        MPJLambdaWrapper<User> idolCountWrapper=new MPJLambdaWrapper<>();
        // 设置粉丝数量查询条件：用户ID等于访问者ID
        fansCountWrapper.eq(User::getId,visitedId) ;
        // 左连接Follow表，连接条件：Follow表的偶像ID等于User表的ID
        fansCountWrapper.leftJoin(Follow.class,Follow::getIdolId, User::getId);
        // 设置关注量查询条件 ： ID等于访问者ID
        idolCountWrapper.eq(User::getId,visitedId);
        // 左连接Follow表，连接条件：Follow表的粉丝ID等于User表的ID
        idolCountWrapper.leftJoin(Follow.class,Follow::getFansId, User::getId) ;
        UserInfoResponse userInfoResponse = userCenterServiceMapper.getUserInfo(visitedId)
                .setFansCount(Math.toIntExact(userMapper.selectJoinCount(fansCountWrapper)))// 设置粉丝数量
                .setIdolCount(Math.toIntExact(userMapper.selectJoinCount(idolCountWrapper)));// 设置关注数量
        // 如果当前selfid>0 , 查询但钱用户是否关注了vistedId的用户
        if(selfId>0){// >0代表登录了
            LambdaQueryWrapper<Follow> followLambdaQueryWrapper=new LambdaQueryWrapper<>();
            followLambdaQueryWrapper.eq(Follow::getFansId,selfId);
            followLambdaQueryWrapper.eq(Follow::getIdolId,visitedId);
            if(followMapper.selectList(followLambdaQueryWrapper).size()>0){
                userInfoResponse.setIsFollowing(true);
            }else {
                userInfoResponse.setIsFollowing(false);
            }
        }
        return Result.data(userInfoResponse);
    }

    /**
     *修改用户信息并发送数据同步消息
     */
    @Override
    public Result<Boolean> editSelfInfo(MultipartFile file, Integer userId, String nickname, String intro) throws ServerException, InsufficientDataException, ErrorResponseException, IOException, NoSuchAlgorithmException, InvalidKeyException, InvalidResponseException, XmlParserException, InternalException {
        Map<String,Object> map=new HashMap<>();
        LambdaUpdateWrapper<User> wrapper=new LambdaUpdateWrapper<>();
        // 根据用户id修改用户信息
        wrapper.eq(User::getId,userId);
        map.put(TABLE_ID,userId);// id : userID
        map.put(OPERATION_TYPE,OPERATION_TYPE_UPDATE);// type : update , 执行更新操作
        map.put(TABLE_NAME,USER_TABLE_NAME);// table : user 表示操作用户表
        if(file!=null){// 头像
            // 用UUID生成头像文件名
            String coverName = UUID.randomUUID().toString().substring(0,10)+file.getOriginalFilename();
            // 将文件上传至MinIO对象存储
            minioClient.putObject(PutObjectArgs.builder().contentType(file.getContentType()).stream(file.getInputStream(),-1,10485760).bucket(bucketName).object(coverName).build());
            // 构造文件访问URL
            String url= filePath+bucketName+"/"+coverName ;
            map.put(USER_COVER,url);// cover : url
            wrapper.set(User::getCover,url);
        }
        if(nickname!=null){
            map.put(USER_NICKNAME,nickname);
            wrapper.set(User::getNickname,nickname);
        }
        if(intro!=null){
            map.put(USER_INTRO,intro);
            wrapper.set(User::getIntro,intro);
        }
        userMapper.update(null,wrapper);
        // 发送数据库变更通知，用于同步更新信息至其他系统或服务

        sendNoticeClient.sendDBChangeNotice(map) ;

        return Result.success(true);
    }
}
