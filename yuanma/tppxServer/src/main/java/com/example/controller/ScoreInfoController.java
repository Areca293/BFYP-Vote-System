package com.example.controller;

import com.example.common.Result;
import com.example.entity.UserAnswerInfo;
import com.example.service.ScoreInfoService;
import com.example.vo.UserAnswerVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/scoreInfo")
public class ScoreInfoController {
    @Autowired
    private ScoreInfoService scoreInfoService;
    @PostMapping("/calculateScore")
    public Result<UserAnswerInfo> calculateScore(@RequestBody UserAnswerVo userAnswerVo){
        return Result.success(scoreInfoService.calculateScore(userAnswerVo));
    }
    @GetMapping("/resultEcharts/{id}")
    public Result resultEcharts(@PathVariable Long id){
        return Result.success(scoreInfoService.resultEcharts(id));
    }
}
