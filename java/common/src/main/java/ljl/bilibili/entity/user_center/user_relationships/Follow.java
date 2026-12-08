package ljl.bilibili.entity.user_center.user_relationships;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("follow")// 表明实体类对应的表
public class Follow {
    @TableId(type = IdType.AUTO)
    private Integer id;

    @TableField("fans_id")
    Integer fansId;

    @TableField("idol_id")
    Integer idolId;

    @TableField(value = "create_time",fill = FieldFill.INSERT)
    LocalDateTime createTime;
}
