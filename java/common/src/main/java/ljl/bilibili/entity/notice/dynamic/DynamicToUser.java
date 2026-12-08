package ljl.bilibili.entity.notice.dynamic;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

// 动态推送表

@Data
@TableName("dynamic_to_user")
@Accessors(chain = true)
public class DynamicToUser {
    @TableId(type = IdType.AUTO)
    Integer id;// 表id

    @TableField("user_id")
    Integer userId;// 粉丝id

    @TableField("dynamic_id")
    Integer dynamicId;// 动态id

    @TableField(value = "status",fill = FieldFill.INSERT)
    Integer status;// 状态
}
