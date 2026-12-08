package ljl.bilibili.video.service.video_production.impl;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.io.FileTypeUtil;
import cn.hutool.core.io.IoUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.minio.errors.*;
import ljl.bilibili.client.file.CustomMultipartFile;
import ljl.bilibili.client.notice.SendNoticeClient;
import ljl.bilibili.client.pojo.UploadVideo;
import ljl.bilibili.entity.user_center.user_info.User;
import ljl.bilibili.entity.video.video_production.upload.Video;
import ljl.bilibili.entity.video.video_production.upload.VideoData;
import ljl.bilibili.mapper.user_center.user_info.UserMapper;
import ljl.bilibili.mapper.video.video_production.upload.VideoDataMapper;
import ljl.bilibili.mapper.video.video_production.upload.VideoMapper;
import ljl.bilibili.util.Result;
import ljl.bilibili.video.pojo.UploadPart;
import ljl.bilibili.video.service.video_production.UploadAndEditService;
import ljl.bilibili.video.vo.request.video_production.DeleteVideoRequest;
import ljl.bilibili.video.vo.request.video_production.EditVideoRequest;
import ljl.bilibili.video.vo.request.video_production.UploadPartRequest;
import ljl.bilibili.video.vo.request.video_production.UploadVideoRequest;
import ljl.bilibili.video.vo.response.video_production.UploadProcessorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.ScreenExtractor;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import static ljl.bilibili.video.constant.Constant.*;

@Slf4j
@Service
public class UploadAndEditServiceImpl implements UploadAndEditService {
    @Resource
    MinioServiceImpl minioService;
    @Resource
    VideoMapper videoMapper;

    @Resource
    UserMapper userMapper;

    @Resource
    SendNoticeClient client;

    @Resource
    VideoDataMapper videoDataMapper;

    @Resource
    RedisTemplate objectRedisTemplate;

    /**
     * 判断是否恶意文件、上传视频到minio、新增视频与视频数据记录、推送视频动态、发送数据同步消息
     */
    @Override
    @Transactional
    public Result<Boolean> uploadTotal(UploadVideoRequest uploadVideoRequest) {
        try {
            Video video = uploadVideoRequest.toEntity() ; // 获取视频实体
            LambdaQueryWrapper<Video> queryWrapper = new LambdaQueryWrapper<>();// 创建qureyMapper
            String coverFile = uploadVideoRequest.getVideoCover();// 获取封面路径
            String url = "http://localhost:9000/video/" + uploadVideoRequest.getUrl();// 构建视频url
            video.setUrl(url);
            if (coverFile != null && coverFile != "") {// 封面存在
//                hasCover=true;
                String prefixPath = "http://localhost:9000/video-cover/" ;// 前缀
                byte[] decodedBytes = java.util.Base64.getDecoder().decode(coverFile);// 解码base64编码的封面数据
//                ByteArrayInputStream bis = new ByteArrayInputStream(decodedBytes);
                // 创建ImageInputStream
//                ImageInputStream iis = ImageIO.createImageInputStream(bis);
                // 读取图片文件格式
//                String imgContentType = getImageFormat(iis);
//                log.info(imgContentType);
                String imgContentType = "image/jpeg";
                String coverFileName = video.getName() + UUID.randomUUID().toString().substring(0, 8) + ".jpg";
                video.setCover(prefixPath + coverFileName);// 设置封面路径
                videoMapper.insert(video); // 插入video表中 ;
                videoDataMapper.insert(new VideoData().setVideoId(video.getId()));// 插入video_data表
                // 创建MultipartFile对象
                CustomMultipartFile coverMultipartFile = new CustomMultipartFile(decodedBytes, coverFileName, imgContentType);
                queryWrapper.eq(Video::getCover, UUID.randomUUID().toString().substring(0, 8) + coverFileName);
                minioService.uploadImgFile(coverFileName, coverMultipartFile.getInputStream(), imgContentType);// 上传封面到minio
                client.sendUploadNotice(new UploadVideo().setVideoId(video.getId()).setVideoName(video.getName()).setUrl(url).setHasCover(true));
                User user = userMapper.selectById(uploadVideoRequest.getUserId());
                // dynamic : 动态的
                client.dynamicNotice(uploadVideoRequest.toCoverDynamic(user, video));
            } else {
                videoMapper.insert(video);
                videoDataMapper.insert(new VideoData().setVideoId(video.getId()));
                client.sendUploadNotice(new UploadVideo().setVideoId(video.getId()).setVideoName(video.getName()).setUrl(url).setHasCover(false));
                User user = userMapper.selectById(uploadVideoRequest.getUserId());
                client.dynamicNotice(uploadVideoRequest.toNoCoverDynamic(user, video));
            }

            CompletableFuture<Void> sendDBChangeNotice = CompletableFuture.runAsync(() -> {
                ObjectMapper objectMapper = new ObjectMapper();
                JavaTimeModule module = new JavaTimeModule();
                // 设置LocalDateTime的序列化方式
                LocalDateTimeSerializer localDateTimeSerializer = new LocalDateTimeSerializer(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                module.addSerializer(LocalDateTime.class, localDateTimeSerializer);
                objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
                objectMapper.registerModule(module);
                Map<String, Object> map = objectMapper.convertValue(video, Map.class);
                map.put(TABLE_NAME, VIDEO_TABLE_NAME);
                map.put(OPERATION_TYPE, OPERATION_TYPE_ADD);
                map.put(VIDEO_ID, map.get(TABLE_ID));
                map.remove(TABLE_ID);
                client.sendDBChangeNotice(map);
            });

//            CompletableFuture.allOf(uploadVideoFuture, sendNoticeFuture).join();
//            if (!uploadVideoSuccess.get()) {
//                log.error("lose");
//            } else {
//                // 所有任务成功
//                log.info("ok");
//            }
            return Result.success(true);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("寄");
        }
    }



    /**
     * 编辑视频并发送数据同步消息
     */
    @Override
    public Result<Boolean> edit(EditVideoRequest editVideoRequest) {
        try {
            Map<String, Object> map = editVideoRequest.toMap();// 存放name , intro , id , userId ;
            MultipartFile videoFile = editVideoRequest.getFile();// 获取文件
            ObjectMapper objectMapper = new ObjectMapper();
            JavaTimeModule module = new JavaTimeModule();
            LocalDateTimeSerializer localDateTimeSerializer = new LocalDateTimeSerializer(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            module.addSerializer(LocalDateTime.class, localDateTimeSerializer);
            objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
            objectMapper.registerModule(module);
            map.put(TABLE_NAME, VIDEO_TABLE_NAME);
            map.put(OPERATION_TYPE, OPERATION_TYPE_UPDATE);
            Video video = editVideoRequest.toEntity();// 将editVideoRequest转换为video实体
            if (videoFile != null) {
                String videoUrl = UUID.randomUUID().toString().substring(0, 10) + editVideoRequest.getName();// 获取视频url
                video.setUrl(videoUrl);
                map.put(VIDEO_URL, videoUrl);
                CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                    try {
                        minioService.uploadVideoFile(videoUrl, videoFile.getInputStream(), videoFile.getContentType());// 更新视频到minio
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }

                });
                CompletableFuture<Void> future1 = CompletableFuture.runAsync(() -> {// 异步
                    while (true) {
                        String key = "encode-count";
                        Integer count = (Integer) objectRedisTemplate.opsForValue().get(key);
                        if (count < 3) {
                            client.sendUploadNotice(new UploadVideo().setVideoId(video.getId()).setUrl(videoUrl).setVideoName(video.getName()));
                            count++;
                            objectRedisTemplate.opsForValue().set(key, count);
                            break;
                        } else {
                            try {
                                Thread.sleep(5000);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            }
                        }

                    }
                });
            }
            MultipartFile coverFile = editVideoRequest.getCover();
            if (coverFile != null) {
                CompletableFuture<Void> completableFuture = CompletableFuture.runAsync(() -> {
                    String coverUrl = UUID.randomUUID().toString().substring(0, 10) + coverFile.getOriginalFilename();
                    map.put(VIDEO_COVER, coverUrl);
                    try {
                        minioService.uploadImgFile(coverUrl, coverFile.getInputStream(), coverFile.getContentType());
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    video.setCover(coverUrl);
                });
            }
            CompletableFuture<Void> completableFuture = CompletableFuture.runAsync(() -> client.sendDBChangeNotice(map));
            videoMapper.updateById(video);
            return Result.success(true);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("寄");
        }
    }

    /**
     * 删除视频并发送数据同步消息
     * ok
     */
    @Override
    @Transactional
    public Result<Boolean> delete(DeleteVideoRequest deleteVideoRequest) {
        LambdaQueryWrapper<Video> deleteVideoWrapper = new LambdaQueryWrapper<>();
        LambdaQueryWrapper<VideoData> deleteVideoDataWrapper = new LambdaQueryWrapper<>();
        deleteVideoWrapper.eq(Video::getUserId, deleteVideoRequest.getUserId());
        deleteVideoWrapper.eq(Video::getId, deleteVideoRequest.getVideoId());
        deleteVideoDataWrapper.eq(VideoData::getVideoId, deleteVideoRequest.getVideoId());
        // 异步发送数据库变更通知
        CompletableFuture<Void> sendDBChangeNotice = CompletableFuture.runAsync(() -> {
            ObjectMapper objectMapper = new ObjectMapper();// 初始化ObjectMapper并配置时间序列化模块和命名策略
            // 创建Java时间模块用于处理Java 8时间API的序列化和反序列化
            JavaTimeModule module = new JavaTimeModule();
            // 定义LocalDateTime的序列化器，使用ISO标准的格式
            LocalDateTimeSerializer localDateTimeSerializer = new LocalDateTimeSerializer(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            // 将LocalDateTime的序列化器添加到Java时间模块中
            module.addSerializer(LocalDateTime.class, localDateTimeSerializer);
            // 设置属性命名策略为下划线命名方式，以匹配数据库字段
            objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
            // 注册Java时间模块到ObjectMapper中
            objectMapper.registerModule(module);
            // 初始化一个包含数据库变更信息的Map，预设大小为3
            Map<String, Object> map = new HashMap<>(3);
            // 将表名、操作类型和视频ID添加到Map中
            map.put(TABLE_NAME, VIDEO_TABLE_NAME);
            map.put(OPERATION_TYPE, OPERATION_TYPE_DELETE);
            map.put(TABLE_ID, deleteVideoRequest.getVideoId());
            client.sendDBChangeNotice(map);
        });
        videoMapper.delete(deleteVideoWrapper);
        videoDataMapper.delete(deleteVideoDataWrapper);
        return Result.success(true);
    }

    /**
     * 前端将完整文件切片并传输到后端，后端记录已上传分片数和总共需要上传片数，当已上传片数达到总数后执行合并，并返回自动截取的视频封面给前端
     * yes
     */
    @Override
    public Result<List<String>> uploadPart(UploadPartRequest uploadPartRequest)
            throws IOException,
            EncoderException,
            ServerException,
            InsufficientDataException,
            ErrorResponseException,
            NoSuchAlgorithmException,
            InvalidKeyException,
            InvalidResponseException,
            XmlParserException,
            InternalException {
        int commaIndex = uploadPartRequest.getResumableIdentifier().indexOf(',');// 获取','的位置
        uploadPartRequest.setResumableIdentifier(uploadPartRequest.getResumableIdentifier().substring(0, commaIndex));// 设置文件标识
        String resumableIdentifier = uploadPartRequest.getResumableIdentifier();// 获取文件标识
        String videoName = "";// 视频名
        String videoCover = "";// 视频封面
//        if(uploadPartRequest.getResumableChunkNumber()==1){
//            String path = Files.createTempDirectory(".tmp").toString();
//            File file = new File(path, "test");
//            InputStream videoFileInputStream = uploadPartRequest.getFile().getInputStream();
//            byte[] bytes=IoUtil.readBytes(videoFileInputStream);
//            ByteArrayInputStream byteArrayInputStream=new ByteArrayInputStream(bytes);
//            Files.copy(byteArrayInputStream, Paths.get(file.getAbsolutePath()), StandardCopyOption.REPLACE_EXISTING);
//            if (!FileTypeUtil.getType(file).equals("mp4")) {
//                file.delete();
//                return Result.error("上传恶意文件");
//            } else {
//                file.delete();
//                log.info("文件无问题");
//            }
//        }
        // 检查 uploadPartMap 中是否存在 resumableIdentifier 的条目，且该条目的 hasCutImg 属性是否为 false
        if (uploadPartMap.get(resumableIdentifier) == null || uploadPartMap.get(resumableIdentifier).getHasCutImg() == false) {
            InputStream videoFileInputStream = uploadPartRequest.getFile().getInputStream();// 获取文件输入流
            byte[] bytes = IoUtil.readBytes(videoFileInputStream);// 转换成字节数组
            ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bytes);// 字节数组输入流
            String filePath = Files.createTempDirectory(".tmp").toString();// 文件路径
            String coverFileName = UUID.randomUUID().toString().substring(0, 10) + ".jpg" ;
            String videoFileName = "video";
            // 创建临时目录
            File directory = new File(filePath);
            File videoFile = new File(filePath, videoFileName);
            File coverFile = new File(directory, coverFileName);
            // 将字节数组中的数据复制到临时目录下的视频文件中
            Files.copy(byteArrayInputStream, Paths.get(videoFile.getAbsolutePath()), StandardCopyOption.REPLACE_EXISTING);
            // 使用ScreenExtractor类从视频中提取一帧图像作为封面，并保存到指定路径
            ScreenExtractor screenExtractor = new ScreenExtractor();
            MultimediaObject multimediaObject = new MultimediaObject(videoFile);
            screenExtractor.renderOneImage(multimediaObject, -1, -1, 1000, coverFile, 1);
            if (coverFile.exists()) {
                log.info("exist");
                InputStream inputStream = new FileInputStream(coverFile);
                String cover = Base64.encode(IoUtil.readBytes(inputStream));
                log.info(cover.substring(0, 20));
                videoFile.delete() ;
                coverFile.delete() ;
                UploadPart uploadPart = uploadPartMap.getOrDefault(resumableIdentifier, new UploadPart());
                uploadPart.setHasCutImg(true);
                uploadPart.setCover(cover);
                uploadPartMap.put(resumableIdentifier, uploadPart);// 将每一个分片上传到map中key为对应的resumableIdentifier的value中
            }
        }
        String name = resumableIdentifier + UUID.randomUUID().toString().substring(0, 10);
        minioService.uploadVideoFile(name, uploadPartRequest.getFile().getInputStream(), VIDEO_TYPE);// 上传分片视频文件

        Map<Integer, String> newUploadPartMap = uploadPartMap.getOrDefault(resumableIdentifier, new UploadPart()).getPartMap();
        newUploadPartMap.put(uploadPartRequest.getResumableChunkNumber(), name) ;
        UploadPart uploadPart = uploadPartMap.getOrDefault(resumableIdentifier, new UploadPart()) ;
        uploadPart.setPartMap(newUploadPartMap) ;
        uploadPartMap.put(resumableIdentifier, uploadPart) ;
        uploadPartMap.get(resumableIdentifier).setTotalCount(uploadPartMap.get(resumableIdentifier).getTotalCount() + 1) ;
        if (uploadPartMap.get(resumableIdentifier).getTotalCount().equals(uploadPartRequest.getResumableTotalChunks())) {// 判断是否所有分片都上传完毕
            log.info("合并");
            videoName = resumableIdentifier + UUID.randomUUID().toString().substring(0, 10);
            videoCover = uploadPartMap.get(resumableIdentifier).getCover();
            minioService.composePart(resumableIdentifier, videoName);// 合并之前上传的视频分片成一个完整的视频文件
        }
        List<String> list = new ArrayList<>();
        list.add(videoName);
        list.add(videoCover);
        return Result.data(list);
    }



    /**
     * 处理断点续传请求的方法
     * 该方法检查给定的块编号是否已存在于上传会话的块映射中
     * 如果存在，则返回HTTP 200响应和标志值true
     * 如果不存在，则返回HTTP 204无内容响应
     *
     * @param resumableIdentifier 断点续传的唯一标识符
     * @param resumableChunkNumber 当前要上传的块编号
     * @return 响应实体，包含处理结果或无内容响应
     */
    @Override
    public ResponseEntity<Result<Boolean>> getProcessor(String resumableIdentifier, Integer resumableChunkNumber) {
        // 日志记录接收到的块编号
        log.info("id" + resumableChunkNumber.toString());
        // 日志记录当前上传会话的块映射状态
        log.info("uploadMap" + uploadPartMap.toString());
        // 日志记录断点续传的唯一标识符
        log.info(resumableIdentifier);
        // 获取上传会话对应的UploadPart对象，如果不存在则新建
        log.info(uploadPartMap.getOrDefault(resumableIdentifier, new UploadPart()).toString());

        // 遍历上传会话的块映射，检查给定的块编号是否存在
        for (Map.Entry<Integer, String> entry : uploadPartMap.getOrDefault(resumableIdentifier, new UploadPart()).getPartMap().entrySet()) {
            // 日志记录当前遍历到的键值对
            log.info("键值对" + entry.toString());
            // 比较当前遍历到的键与给定的块编号
            log.info(entry.getKey().intValue() + "和" + resumableChunkNumber.intValue());
            if (entry.getKey().intValue() == (resumableChunkNumber.intValue())) {
                // 如果块编号存在，则返回HTTP 200响应和标志值true
                log.info("200");
                return ResponseEntity.ok(Result.data(true));
            }
        }
        // 如果块编号不存在，则返回HTTP 204无内容响应
        return ResponseEntity.noContent().build();
    }

    private static String getImageFormat(ImageInputStream iis) throws IOException {
        Iterator<ImageReader> imageReaders = ImageIO.getImageReaders(iis);

        if (imageReaders.hasNext()) {
            ImageReader reader = imageReaders.next();
            return reader.getFormatName();
        }

        return null;
    }
}
