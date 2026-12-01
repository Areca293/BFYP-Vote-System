package com.example.vo;
import java.util.List;

public class UserAnswerVo {
    private Long userId;
    private List<UserAnswerListVo> userAnswerListVoList;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public List<UserAnswerListVo> getUserAnswerListVoList() {
        return userAnswerListVoList;
    }

    public void setUserAnswerListVoList(List<UserAnswerListVo> userAnswerListVoList) {
        this.userAnswerListVoList = userAnswerListVoList;
    }
}
