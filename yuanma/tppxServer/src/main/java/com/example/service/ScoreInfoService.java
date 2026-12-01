package com.example.service;

import com.example.dao.ToupiaobiaotiInfoDao;
import com.example.dao.UserAnswerInfoDao;
import com.example.dao.XuanxiangInfoDao;
import com.example.entity.ToupiaobiaotiInfo;
import com.example.entity.UserAnswerInfo;
import com.example.entity.XuanxiangInfo;
import com.example.util.StringArrayUtil;
import com.example.vo.*;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class ScoreInfoService {
    @Resource
    private UserAnswerInfoDao userAnswerInfoDao;
    @Resource
    private ToupiaobiaotiInfoDao toupiaobiaotiInfoDao;
    @Resource
    private XuanxiangInfoDao xuanxiangInfoDao;
    public UserAnswerInfo calculateScore(UserAnswerVo userAnswerVo) {
        List<UserAnswerListVo> userAnswerListVos = userAnswerVo.getUserAnswerListVoList();
        List<Long> userAnswerList = new ArrayList<>();
        List<Long> questionIdList = new ArrayList<>();
        for (UserAnswerListVo userAnswerListVo : userAnswerListVos) {
            //记载用户的答案
            userAnswerList.add(userAnswerListVo.getUserAnswer());
            questionIdList.add(userAnswerListVo.getQuestionId());
        }
        UserAnswerInfo userAnswerInfo = new UserAnswerInfo();
        userAnswerInfo.setBiaotiID(questionIdList.toString());
        userAnswerInfo.setUserAnswer(userAnswerList.toString());
        userAnswerInfoDao.insert(userAnswerInfo);
        return userAnswerInfo;
    }

    public Object resultEcharts(Long id) {
        UserAnswerInfo findUserAnswerInfo = userAnswerInfoDao.selectByPrimaryKey(id);
        String findUserbiaotiID = findUserAnswerInfo.getBiaotiID();
        findUserbiaotiID = findUserbiaotiID.replace(" ","");
        long[] findUserbiaotiIds = StringArrayUtil.toLongArray(findUserbiaotiID);
        String findUserAnswer = findUserAnswerInfo.getUserAnswer();
        findUserAnswer = findUserAnswer.replace(" ","");
        long[] findUserAnswers = StringArrayUtil.toLongArray(findUserAnswer);
        List<UserAnswerListVo> userAnswerListVos = new ArrayList<>();
        for(int i = 0 ; i < findUserAnswers.length ; i++){
            Long xuanxiangId = findUserAnswers[i];
            XuanxiangInfo xuanxiangInfo = xuanxiangInfoDao.selectByPrimaryKey(xuanxiangId);
            Long toupiaoId = findUserbiaotiIds[i];
            ToupiaobiaotiInfo toupiaobiaotiInfo = toupiaobiaotiInfoDao.selectByPrimaryKey(toupiaoId);
            UserAnswerListVo userAnswerListVo = new UserAnswerListVo();
            userAnswerListVo.setToupiaobiaotiInfo(toupiaobiaotiInfo);
            userAnswerListVo.setXuanxiangInfo(xuanxiangInfo);
            userAnswerListVos.add(userAnswerListVo);
        }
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
        result.add(userAnswerListVos);
        return result;
    }
}
