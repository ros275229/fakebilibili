package ljl.bilibili.video.vo.request.video_production;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class UploadPartRequest {
    MultipartFile file;// 待上传的文件
    Integer resumableTotalChunks;// 表示文件分割之后的总块数
    String resumableIdentifier;// 标识特定的上传文件标识
    Integer resumableChunkNumber;// 当前上传的文件块编号
}
