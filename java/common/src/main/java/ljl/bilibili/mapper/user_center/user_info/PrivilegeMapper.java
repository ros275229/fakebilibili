package ljl.bilibili.mapper.user_center.user_info;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import ljl.bilibili.entity.user_center.user_info.Privilege;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PrivilegeMapper extends BaseMapper<Privilege> {
    @Select("select * from privilege where user_id=#{userId}")
    Privilege getByVUserId(Integer userId);
}
