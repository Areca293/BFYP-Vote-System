package com.example.entity;

import javax.persistence.*;

@Table(name = "user_answer_info")
public class UserAnswerInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "userAnswer")
    private String userAnswer;
    @Column(name = "biaotiID")
    private String biaotiID;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUserAnswer() {
        return userAnswer;
    }

    public void setUserAnswer(String userAnswer) {
        this.userAnswer = userAnswer;
    }

    public String getBiaotiID() {
        return biaotiID;
    }

    public void setBiaotiID(String biaotiID) {
        this.biaotiID = biaotiID;
    }
}
