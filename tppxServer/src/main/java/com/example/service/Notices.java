package com.example.service;

import com.example.exception.CustomException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.Map;

@Service
public class Notices {
    private static final String FROM = " FROM xinwentongzhi_info n LEFT JOIN bfyp_removed_notice r ON r.notice_id=n.id ";
    private static final String PUBLIC = "r.notice_id IS NULL AND n.status='是'";
    private static final String SUMMARY = "SELECT n.id,n.biaoti AS title,n.zhaiyao AS summary,"
            + "UNIX_TIMESTAMP(n.addtime)*1000 AS createdAt";
    private final JdbcTemplate db;

    public Notices(JdbcTemplate db) {
        this.db = db;
    }

    public static final class Edit {
        public String title;
        public String summary;
        public String body;

        void validate() {
            title = title == null ? "" : title.trim();
            summary = summary == null ? "" : summary.trim();
            if (title.isEmpty() || title.length() > 50 || summary.length() > 500
                    || (body != null && body.length() > 8000)) {
                throw new CustomException("INVALID_NOTICE", "标题须为 1–50 字，摘要最多 500 字，正文最多 8000 字");
            }
        }
    }

    public List<Map<String,Object>> publicList() {
        return db.queryForList(SUMMARY + FROM + "WHERE " + PUBLIC + " ORDER BY n.id DESC LIMIT 20");
    }

    public Map<String,Object> publicDetail(int id) {
        return single(db.queryForList(SUMMARY + ",n.neirong AS content" + FROM + "WHERE n.id=? AND " + PUBLIC, id));
    }

    public List<Map<String,Object>> manageList(boolean removed, long before) {
        return db.queryForList(SUMMARY + ",n.status,n.faburen AS author,n.neirong AS content,r.removed_at AS removedAt"
                        + FROM + "WHERE n.id<? AND r.notice_id IS " + (removed ? "NOT NULL" : "NULL")
                        + " ORDER BY n.id DESC LIMIT 21", before);
    }

    @Transactional
    public int create(Edit notice, String author) {
        notice.validate();
        db.update("INSERT INTO xinwentongzhi_info (biaoti,zhaiyao,neirong,leibie,faburen,status,dianjilv) "
                        + "VALUES (?,?,?,'通知公告',?,'否','0')",
                notice.title, notice.summary, html(notice.body), author);
        return db.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
    }

    @Transactional
    public void edit(int id, Edit notice) {
        lock(id, false);
        notice.validate();
        db.update("UPDATE xinwentongzhi_info SET biaoti=?,zhaiyao=?,neirong=COALESCE(?,neirong) WHERE id=?",
                notice.title, notice.summary, notice.body == null ? null : html(notice.body), id);
    }

    @Transactional
    public void setPublished(int id, boolean published) {
        lock(id, false);
        db.update("UPDATE xinwentongzhi_info SET status=? WHERE id=?", published ? "是" : "否", id);
    }

    @Transactional
    public void setRemoved(int id, boolean removed) {
        lock(id, true);
        if (removed) {
            db.update("INSERT IGNORE INTO bfyp_removed_notice (notice_id,removed_at) VALUES (?,?)",
                    id, System.currentTimeMillis());
        } else {
            db.update("DELETE FROM bfyp_removed_notice WHERE notice_id=?", id);
        }
    }

    private void lock(int id, boolean includeRemoved) {
        if (db.queryForList("SELECT id FROM xinwentongzhi_info WHERE id=? FOR UPDATE", Integer.class, id).isEmpty()) {
            throw missing();
        }
        if (!includeRemoved && db.queryForObject("SELECT COUNT(*) FROM bfyp_removed_notice WHERE notice_id=?",
                Long.class, id) > 0) throw missing();
    }

    private static Map<String,Object> single(List<Map<String,Object>> rows) {
        if (rows.isEmpty()) throw missing();
        return rows.get(0);
    }

    private static CustomException missing() {
        return new CustomException("NOTICE_NOT_FOUND", "公告不存在或尚未发布");
    }

    private static String html(String content) {
        if (content == null || content.trim().isEmpty()) return "";
        return "<p>" + HtmlUtils.htmlEscape(content.trim()).replace("\r\n", "\n").replace("\n", "<br>") + "</p>";
    }
}
