package com.example.controller;

import com.example.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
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
}
