package com.example.controller;

import com.example.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/echarts")
public class EchartsController {
    private final JdbcTemplate db;

    public EchartsController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping("/getTotal")
    public Result<Map<String, Object>> getTotal() {
        return Result.success(db.queryForMap("SELECT "
                + "(SELECT COUNT(*) FROM yonghu) AS userInfo,"
                + "(SELECT COUNT(*) FROM admin_info) AS adminInfo,"
                + "(SELECT COUNT(*) FROM toupiaobiaoti_info t WHERE NOT EXISTS (SELECT 1 FROM bfyp_removed_poll r WHERE r.poll_id=t.id)) AS toupiaoInfo,"
                + "(SELECT COUNT(*) FROM bfyp_ballot) AS verifiedBallots,"
                + "(SELECT COUNT(*) FROM user_answer_info) AS archivedRecords,"
                + "(SELECT COUNT(*) FROM bfyp_ballot) + (SELECT COUNT(*) FROM user_answer_info) AS touInfo"));
    }
}
