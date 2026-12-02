package com.example.controller;

import com.example.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class PublishedNoticeController {
    private final JdbcTemplate db;

    public PublishedNoticeController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping("/api/notices")
    public Result<List<Map<String, Object>>> list() {
        return Result.success(db.queryForList("SELECT id,biaoti AS title,zhaiyao AS summary,"
                + "UNIX_TIMESTAMP(addtime)*1000 AS createdAt FROM xinwentongzhi_info "
                + "WHERE status='是' ORDER BY id DESC LIMIT 20"));
    }

    @GetMapping("/api/notices/{id}")
    public Result<Map<String, Object>> detail(@PathVariable int id) {
        List<Map<String,Object>> notices = db.queryForList("SELECT id,biaoti AS title,zhaiyao AS summary,"
                + "neirong AS content,UNIX_TIMESTAMP(addtime)*1000 AS createdAt FROM xinwentongzhi_info "
                + "WHERE id=? AND status='是'", id);
        return notices.isEmpty() ? Result.error("NOTICE_NOT_FOUND", "公告不存在或尚未发布")
                : Result.success(notices.get(0));
    }
}
