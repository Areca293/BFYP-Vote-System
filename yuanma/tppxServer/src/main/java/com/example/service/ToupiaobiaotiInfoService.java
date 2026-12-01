package com.example.service;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import com.example.dao.ToupiaobiaotiInfoDao;
//kuabiaojisuan1
import com.example.dao.XuanxiangInfoDao;
import com.example.entity.*;
import com.example.vo.AnswersVo;
import com.example.vo.BiaotixuanxiangVo;
import com.example.vo.QuestionInfoVo;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import com.example.entity.ToupiaobiaotiInfo;
//kuabiaojisuan2
import com.example.exception.CustomException;
import com.example.common.ResultCode;
import com.example.vo.ToupiaobiaotiInfoVo;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import cn.hutool.crypto.SecureUtil;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class ToupiaobiaotiInfoService {

    @Resource
    private ToupiaobiaotiInfoDao toupiaobiaotiInfoDao;
    @Resource
    private XuanxiangInfoDao xuanxiangInfoDao;

	//kuabiaojisuan3

    public ToupiaobiaotiInfo add(ToupiaobiaotiInfo toupiaobiaotiInfo) {
        //shangxchxuantupxian
        // 唯一校验

      // toupiaobiaotiInfo.setAccount((double) 0);

        toupiaobiaotiInfoDao.insertSelective(toupiaobiaotiInfo);
        return toupiaobiaotiInfo;
    }

    public void delete(Long id) {
        toupiaobiaotiInfoDao.deleteByPrimaryKey(id);
    }

    public void update(ToupiaobiaotiInfo toupiaobiaotiInfo) {
        //shangxchxuantupxian
		//youdianzan
        toupiaobiaotiInfoDao.updateByPrimaryKeySelective(toupiaobiaotiInfo);
    }

    public ToupiaobiaotiInfo findById(Long id) {
        return toupiaobiaotiInfoDao.selectByPrimaryKey(id);
    }

    public List<ToupiaobiaotiInfoVo> findAll() {
        return toupiaobiaotiInfoDao.findByBiaoti("all");
    }

    public PageInfo<ToupiaobiaotiInfoVo> findPage(String biaoti, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        PageHelper.startPage(pageNum, pageSize);

		List<ToupiaobiaotiInfoVo> all=null;
        Account user = (Account) request.getSession().getAttribute("user");
        if (user.getLevel().equals("管理员")) {all = toupiaobiaotiInfoDao.findByBiaoti(biaoti);}


        return PageInfo.of(all);
    }

	public PageInfo<ToupiaobiaotiInfoVo> findPageqt(String biaoti, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        PageHelper.startPage(pageNum, pageSize);

		List<ToupiaobiaotiInfoVo> all=null;
        Account user = (Account) request.getSession().getAttribute("user");
        all = toupiaobiaotiInfoDao.findByBiaoti(biaoti);




        return PageInfo.of(all);
    }

   // public ToupiaobiaotiInfoVo findByUserName(String name) {
//        return toupiaobiaotiInfoDao.findByUsername(name);
//    }

	//yoxulogindenxglu

    public void changeStatus(Long id) {
        ToupiaobiaotiInfo toupiaobiaotiInfo = toupiaobiaotiInfoDao.selectByPrimaryKey(id);
        if(toupiaobiaotiInfo.getStatus().equals("是")){
            toupiaobiaotiInfo.setStatus("否");
            toupiaobiaotiInfoDao.updateByPrimaryKey(toupiaobiaotiInfo);
        }else if(toupiaobiaotiInfo.getStatus().equals("否")){
            toupiaobiaotiInfo.setStatus("是");
            toupiaobiaotiInfoDao.updateByPrimaryKey(toupiaobiaotiInfo);
        }
    }

    public List<XuanxiangInfo> getAnswersByQuestionId(Long questionId) {
        List<XuanxiangInfo> answerInfoList = toupiaobiaotiInfoDao.getAnswersByQuestionId(questionId);
        return answerInfoList;
    }

    public void submitAnswer(BiaotixuanxiangVo biaotiXuanxiangVo) {
        xuanxiangInfoDao.deleteAllQuestionAnswers(biaotiXuanxiangVo.getBiaotiID());
        List<AnswersVo> answersVoList = biaotiXuanxiangVo.getAnswers();
        for (AnswersVo answersVo : answersVoList) {
            XuanxiangInfo xuanxiangInfo = new XuanxiangInfo();
            xuanxiangInfo.setBiaotiID(biaotiXuanxiangVo.getBiaotiID());
            xuanxiangInfo.setXuanxiangmingcheng(answersVo.getXuanxiangmingcheng());
            xuanxiangInfo.setAddtime(DateUtil.formatDate(new Date()));
            xuanxiangInfoDao.insert(xuanxiangInfo);
        }
    }

    public List<QuestionInfoVo> frontFindAll() {
        List<QuestionInfoVo> questionInfoVos = toupiaobiaotiInfoDao.frontFindAll();
        return questionInfoVos;
    }
    //ddaizdhifu
	//youtixing





}
