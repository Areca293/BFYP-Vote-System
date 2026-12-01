package com.example.controller;

import cn.hutool.json.JSONObject;
import com.example.common.Result;
import com.example.dao.*;
import com.example.entity.AdminInfo;
import com.example.entity.ToupiaobiaotiInfo;
import com.example.entity.UserAnswerInfo;
import com.example.entity.Yonghu;
import com.example.util.StringArrayUtil;
import com.example.vo.EchartsData;
import com.example.vo.XuanxiangInfoVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/echarts")
public class EchartsController {

	@Resource
	private AdminInfoDao adminInfoDao;
	@Resource
    private YonghuDao yonghuDao;
	@Resource
    private ToupiaobiaotiInfoDao toupiaobiaotiInfoDao;
	@Resource
    private UserAnswerInfoDao userAnswerInfoDao;
	@Resource
    private XuanxiangInfoDao xuanxiangInfoDao;
    @GetMapping("/getTotal")
    Result<Map<String, Object>> getTotal() {
        Map<String, Object> map = new HashMap<>(4);
      //   获取用户总数
        map.put("userInfo", yonghuDao.count() == null ? 0 : yonghuDao.count());
        map.put("adminInfo", adminInfoDao.count() == null ? 0 : adminInfoDao.count());
        map.put("toupiaoInfo", toupiaobiaotiInfoDao.count() == null ? 0 : toupiaobiaotiInfoDao.count());
        map.put("touInfo", userAnswerInfoDao.count() == null ? 0 : userAnswerInfoDao.count());
        return Result.success(map);
    }

    @GetMapping("/tongji")
    Result getEchartsData() {
        HashMap<Long,HashMap<String,Integer>> biaotiMap = new HashMap<>();
        HashMap<Long,ToupiaobiaotiInfo> biaotiObjectMap = new HashMap<>();
        List<UserAnswerInfo> userAnswerInfoList = userAnswerInfoDao.selectAll();
        List<ToupiaobiaotiInfo> toupiaobiaotiInfoList = toupiaobiaotiInfoDao.frontAllYouxuanxiang();
        for (ToupiaobiaotiInfo toupiaobiaotiInfo : toupiaobiaotiInfoList) {
            biaotiObjectMap.put(toupiaobiaotiInfo.getId(),toupiaobiaotiInfo);
            List<XuanxiangInfoVo> xuanxiangInfoList = xuanxiangInfoDao.findByBiaotiID(toupiaobiaotiInfo.getId().toString());
            HashMap<String,Integer> biaotiMapItem = new HashMap<>();
            for (XuanxiangInfoVo xuanxiangInfoVo : xuanxiangInfoList) {
                biaotiMapItem.put(xuanxiangInfoVo.getXuanxiangmingcheng(),0);
            }
            biaotiMap.put(toupiaobiaotiInfo.getId(),biaotiMapItem);
        }
        for (UserAnswerInfo userAnswerInfo : userAnswerInfoList) {
            String biaotiID = userAnswerInfo.getBiaotiID();
            biaotiID = biaotiID.replace(" ","");
            long[] biaotiIds = StringArrayUtil.toLongArray(biaotiID);
            String userAnswer = userAnswerInfo.getUserAnswer();
            userAnswer = userAnswer.replace(" ","");
            long[] userAnswers = StringArrayUtil.toLongArray(userAnswer);
            for(int i = 0 ;i < biaotiIds.length;i++){
                Long btID = biaotiIds[i];
                ToupiaobiaotiInfo toupiaobiaotiInfo = toupiaobiaotiInfoDao.selectByPrimaryKey(btID);
                if(toupiaobiaotiInfo!=null){
                    HashMap<String,Integer> countMap = biaotiMap.get(toupiaobiaotiInfo.getId());
                    List<XuanxiangInfoVo> xuanxiangInfos = xuanxiangInfoDao.findByBiaotiID(btID.toString());
                    for (XuanxiangInfoVo xuanxiangInfo : xuanxiangInfos) {
                        boolean b = false;
                        for (long answer : userAnswers) {
                            if(xuanxiangInfo.getId().equals(answer)){
                                b = true;
                            }
                        }
                        if(b){
                            countMap.put(xuanxiangInfo.getXuanxiangmingcheng(),1+countMap.get(xuanxiangInfo.getXuanxiangmingcheng()));
                        }
                    }
                    biaotiMap.put(toupiaobiaotiInfo.getId(),countMap);
                }
            }
        }
        List<Object> result = new ArrayList<>();
        result.add(biaotiMap.values());
        result.add(biaotiObjectMap.values());
        return Result.success(result);
    }
}
