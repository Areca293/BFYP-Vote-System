package com.example.vote;

import cn.hutool.crypto.SecureUtil;
import com.example.common.PasswordHashes;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static com.example.vote.VoteRules.error;

@Service
public class MemberSessions {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long SESSION_LIFETIME = 7L * 24 * 60 * 60 * 1000;
    private final JdbcTemplate db;

    public MemberSessions(JdbcTemplate db) {
        this.db = db;
    }

    public static final class Member {
        public final long id;
        public final String name;

        Member(long id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static final class Login {
        public final Member member;
        public final String token;

        Login(Member member, String token) {
            this.member = member;
            this.token = token;
        }
    }

    @Transactional
    public Login register(String name, String password) {
        String username = name == null ? "" : name.trim();
        if (username.length() < 2 || username.length() > 32 || !PasswordHashes.validForNewPassword(password)) {
            throw error("INVALID_ACCOUNT", "用户名须为 2–32 字，密码至少 8 字符且不超过 72 字节");
        }
        String hash = PasswordHashes.hash(password);
        db.queryForObject("SELECT name FROM bfyp_vote_guard WHERE name='accounts' FOR UPDATE", String.class);
        if (db.queryForObject("SELECT COUNT(*) FROM yonghu WHERE name=?", Long.class, username) > 0) {
            throw error("ACCOUNT_EXISTS", "用户名已被使用");
        }
        db.update("INSERT INTO yonghu (name,password) VALUES (?,?)", username, hash);
        long id = db.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return newSession(new Member(id, username));
    }

    @Transactional
    public Login login(String name, String password) {
        if (name == null || password == null || name.length() > 255 || password.length() > 255) {
            throw error("BAD_CREDENTIALS", "用户名或密码不正确");
        }
        List<Map<String,Object>> accounts = db.queryForList(
                "SELECT id,name,password FROM yonghu WHERE name=? ORDER BY id", name.trim());
        // Older databases may have duplicate names. A matching password must resolve to one account.
        Member member = null;
        String oldHash = null;
        for (Map<String,Object> row : accounts) {
            String hash = (String) row.get("password");
            if (!PasswordHashes.matches(password, hash)) continue;
            if (member != null) throw error("BAD_CREDENTIALS", "用户名或密码不正确");
            member = new Member(((Number) row.get("id")).longValue(), (String) row.get("name"));
            oldHash = hash;
        }
        if (member == null) throw error("BAD_CREDENTIALS", "用户名或密码不正确");
        if (PasswordHashes.legacy(oldHash) && PasswordHashes.fitsBcrypt(password)) {
            db.update("UPDATE yonghu SET password=? WHERE id=? AND password=?", PasswordHashes.hash(password), member.id, oldHash);
        }
        return newSession(member);
    }

    @Transactional
    public Login loginWithWechat(WechatCodeExchange.Identity identity) {
        db.queryForObject("SELECT name FROM bfyp_vote_guard WHERE name='accounts' FOR UPDATE", String.class);
        List<Member> accounts = db.query("SELECT y.id,y.name FROM bfyp_wechat_member w "
                        + "JOIN yonghu y ON y.id=w.member_id WHERE w.app_id=? AND w.open_id=?",
                (rs, row) -> new Member(rs.getLong("id"), rs.getString("name")), identity.appId, identity.openId);
        if (!accounts.isEmpty()) return newSession(accounts.get(0));
        String name = "微信用户 " + SecureUtil.sha256(identity.appId + ":" + identity.openId).substring(0, 10);
        db.update("INSERT INTO yonghu (name) VALUES (?)", name);
        long id = db.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        db.update("INSERT INTO bfyp_wechat_member (app_id,open_id,member_id) VALUES (?,?,?)",
                identity.appId, identity.openId, id);
        return newSession(new Member(id, name));
    }

    private Login newSession(Member member) {
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        long now = System.currentTimeMillis();
        db.update("DELETE FROM bfyp_member_session WHERE expires_at<=?", now);
        db.update("INSERT INTO bfyp_member_session VALUES (?,?,?)", SecureUtil.sha256().digest(token),
                member.id, now + SESSION_LIFETIME);
        return new Login(member, token);
    }

    public Member resolve(String authorization) {
        if (authorization == null || !authorization.matches("Bearer [A-Za-z0-9_-]{43}")) return null;
        return db.query("SELECT y.id,y.name FROM bfyp_member_session s JOIN yonghu y ON y.id=s.member_id "
                        + "WHERE s.token_hash=? AND s.expires_at>?",
                (rs, i) -> new Member(rs.getLong("id"), rs.getString("name")),
                SecureUtil.sha256().digest(authorization.substring(7)), System.currentTimeMillis())
                .stream().findFirst().orElse(null);
    }

    public void logout(String authorization) {
        if (authorization != null && authorization.matches("Bearer [A-Za-z0-9_-]{43}")) {
            db.update("DELETE FROM bfyp_member_session WHERE token_hash=?",
                    SecureUtil.sha256().digest(authorization.substring(7)));
        }
    }

    public Member require(String authorization) {
        Member member = resolve(authorization);
        if (member == null) throw error("SIGN_IN", "请先登录");
        return member;
    }
}
