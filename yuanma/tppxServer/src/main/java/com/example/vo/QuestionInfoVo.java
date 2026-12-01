package com.example.vo;

import com.example.entity.XuanxiangInfo;

import java.util.List;

public class QuestionInfoVo {
    private Long id;
    private String name;
    private List<XuanxiangInfo> xuanxiangInfoList;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<XuanxiangInfo> getXuanxiangInfoList() {
        return xuanxiangInfoList;
    }

    public void setXuanxiangInfoList(List<XuanxiangInfo> xuanxiangInfoList) {
        this.xuanxiangInfoList = xuanxiangInfoList;
    }
}
