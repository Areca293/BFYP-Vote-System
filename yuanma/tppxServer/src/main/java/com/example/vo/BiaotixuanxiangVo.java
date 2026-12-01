package com.example.vo;
import java.util.List;

public class BiaotixuanxiangVo {
    private String biaotiID;
    private List<AnswersVo> answers;

    public String getBiaotiID() {
        return biaotiID;
    }

    public void setBiaotiID(String biaotiID) {
        this.biaotiID = biaotiID;
    }

    public List<AnswersVo> getAnswers() {
        return answers;
    }

    public void setAnswers(List<AnswersVo> answers) {
        this.answers = answers;
    }
}
