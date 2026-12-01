package com.example.dao;

import com.example.entity.UserAnswerInfo;
import org.apache.ibatis.annotations.Select;
import tk.mybatis.mapper.common.Mapper;

public interface UserAnswerInfoDao extends Mapper<UserAnswerInfo> {
    @Select("select count(id) from `user_answer_info`")
    Integer count();
}
