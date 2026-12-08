package ljl.bilibili.client.pojo;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class UploadVideo {
    private Integer videoId;// 视频id ;
    private String url;// 地址
    private String videoName; // 视频名称
    private Boolean hasCover;// 是否包含封面
}
