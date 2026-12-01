package com.example.service;

import cn.hutool.core.collection.CollectionUtil;
import com.example.dao.XuanxiangInfoDao;
//kuabiaojisuan1
import com.example.entity.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import com.example.entity.XuanxiangInfo;
//kuabiaojisuan2
import com.example.exception.CustomException;
import com.example.common.ResultCode;
import com.example.vo.XuanxiangInfoVo;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import cn.hutool.crypto.SecureUtil;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;

@Service
public class XuanxiangInfoService {

    @Resource
    private XuanxiangInfoDao xuanxiangInfoDao;
	
	
	//kuabiaojisuan3

    public XuanxiangInfo add(XuanxiangInfo xuanxiangInfo) {
        //shangxchxuantupxian
        // 唯一校验
        
      // xuanxiangInfo.setAccount((double) 0);
	  
        xuanxiangInfoDao.insertSelective(xuanxiangInfo);
        return xuanxiangInfo;
    }

    public void delete(Long id) {
        xuanxiangInfoDao.deleteByPrimaryKey(id);
    }

    public void update(XuanxiangInfo xuanxiangInfo) {
        //shangxchxuantupxian
		//youdianzan
        xuanxiangInfoDao.updateByPrimaryKeySelective(xuanxiangInfo);
    }

    public XuanxiangInfo findById(Long id) {
        return xuanxiangInfoDao.selectByPrimaryKey(id);
    }
	
    public List<XuanxiangInfoVo> findAll() {
        return xuanxiangInfoDao.findByBiaotiID("all");
    }

    public PageInfo<XuanxiangInfoVo> findPage(String biaotiID, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        PageHelper.startPage(pageNum, pageSize);
		
		List<XuanxiangInfoVo> all=null;
        Account user = (Account) request.getSession().getAttribute("user");
        if (user.getLevel().equals("管理员")) {all = xuanxiangInfoDao.findByBiaotiID(biaotiID);}
		
        
        return PageInfo.of(all);
    }
	
	public PageInfo<XuanxiangInfoVo> findPageqt(String biaotiID, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        PageHelper.startPage(pageNum, pageSize);
		
		List<XuanxiangInfoVo> all=null;
        Account user = (Account) request.getSession().getAttribute("user");
        all = xuanxiangInfoDao.findByBiaotiID(biaotiID);
		
	
	
        
        return PageInfo.of(all);
    }

   // public XuanxiangInfoVo findByUserName(String name) {
//        return xuanxiangInfoDao.findByUsername(name);
//    }

	//yoxulogindenxglu
	
    public void changeStatus(Long id) {
        XuanxiangInfo xuanxiangInfo = xuanxiangInfoDao.selectByPrimaryKey(id);
        if(xuanxiangInfo.getStatus().equals("是")){
            xuanxiangInfo.setStatus("否");
            xuanxiangInfoDao.updateByPrimaryKey(xuanxiangInfo);
        }else if(xuanxiangInfo.getStatus().equals("否")){
            xuanxiangInfo.setStatus("是");
            xuanxiangInfoDao.updateByPrimaryKey(xuanxiangInfo);
        }
    }
	//ddaizdhifu
	//youtixing
	
	
	
	
	
}
