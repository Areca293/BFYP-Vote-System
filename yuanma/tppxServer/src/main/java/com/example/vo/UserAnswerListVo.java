package com.example.vo;

import com.example.entity.ToupiaobiaotiInfo;
import com.example.entity.XuanxiangInfo;

import java.beans.Transient;

public class UserAnswerListVo {
    private Long userAnswer;
    private Long questionId;

    private ToupiaobiaotiInfo toupiaobiaotiInfo;
    private XuanxiangInfo xuanxiangInfo;

    public ToupiaobiaotiInfo getToupiaobiaotiInfo() {
        return toupiaobiaotiInfo;
    }

    public void setToupiaobiaotiInfo(ToupiaobiaotiInfo toupiaobiaotiInfo) {
        this.toupiaobiaotiInfo = toupiaobiaotiInfo;
    }

    public XuanxiangInfo getXuanxiangInfo() {
        return xuanxiangInfo;
    }

    public void setXuanxiangInfo(XuanxiangInfo xuanxiangInfo) {
        this.xuanxiangInfo = xuanxiangInfo;
    }

    public Long getUserAnswer() {
        return userAnswer;
    }

    public void setUserAnswer(Long userAnswer) {
        this.userAnswer = userAnswer;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }
}
