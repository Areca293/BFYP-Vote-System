package com.example.dao;
import com.example.entity.Account;
import com.example.entity.ToupiaobiaotiInfo;

import com.example.entity.XuanxiangInfo;
import com.example.vo.QuestionInfoVo;
import com.example.vo.ToupiaobiaotiInfoVo;
import com.example.vo.YonghuVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;
import java.util.Map;

@Repository
public interface ToupiaobiaotiInfoDao extends Mapper<ToupiaobiaotiInfo> {
    List<ToupiaobiaotiInfoVo> findByBiaoti(@Param("biaoti") String biaoti);

    int checkRepeat(@Param("column") String column, @Param("value") String value, @Param("id") Long id);

    Integer count();

	@Select("select * from toupiaobiaoti_info where biaoti = #{biaoti}")
    ToupiaobiaotiInfo selectByBiaoti(String biaoti);

	@Select("SELECT * FROM toupiaobiaoti_info order by id")
    List<Map<String, Object>> daochuexcel();


    @Select("select * from xuanxiang_info where biaotiID = #{questionId}")
    List<XuanxiangInfo> getAnswersByQuestionId(Long questionId);

    List<QuestionInfoVo> frontFindAll();

    List<QuestionInfoVo> findAll();

    List<ToupiaobiaotiInfo> frontAllYouxuanxiang();


    //wexixinxzhuaxnyoxng



}
