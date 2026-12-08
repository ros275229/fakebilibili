package ljl.bilibili.entity.video.video_production.upload;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.Date;
@Data
@TableName("video")
@Accessors(chain = true)
public class Video {
    @TableId(type = IdType.AUTO)
    private Integer id;// 视频id

    @TableField(value = "create_time",fill = FieldFill.INSERT)
    private LocalDateTime createTime;// 创建时间

    @TableField("user_id")
    private Integer userId;// 作者id

    @TableField("intro")
    private String intro;// 介绍

    @TableField("length")
    private String length;// 长度

    @TableField("name")
    private String name;// 名字

    @TableField("url")
    private String url;// 地址

    @TableField("cover")
    private String cover; // 封面
}
