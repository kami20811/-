package com.kami.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kami.exam.domain.SysUser;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("select r.code from sys_role r join sys_user_role ur on r.id = ur.role_id where ur.user_id = #{userId}")
    List<String> selectRoleCodes(long userId);
}
