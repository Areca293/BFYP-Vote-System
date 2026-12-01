package com.example.dao;
import com.example.entity.Account;
import com.example.entity.XuanxiangInfo;

import com.example.vo.XuanxiangInfoVo;
import com.example.vo.YonghuVo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;
import java.util.Map;

@Repository
public interface XuanxiangInfoDao extends Mapper<XuanxiangInfo> {
    List<XuanxiangInfoVo> findByBiaotiID(@Param("biaotiID") String biaotiID);

    int checkRepeat(@Param("column") String column, @Param("value") String value, @Param("id") Long id);

    Integer count();

	@Select("select * from xuanxiang_info where biaotiID = #{biaotiID}")
    XuanxiangInfo selectByBiaotiID(String biaotiID);

	@Select("SELECT * FROM xuanxiang_info order by id")
    List<Map<String, Object>> daochuexcel();

	@Delete("delete from xuanxiang_info where biaotiID = #{biaotiId}")
    void deleteAllQuestionAnswers(String biaotiId);


    //wexixinxzhuaxnyoxng



}
