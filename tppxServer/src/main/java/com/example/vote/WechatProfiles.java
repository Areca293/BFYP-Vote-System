package com.example.vote;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static com.example.vote.VoteRules.error;

@Service
public class WechatProfiles {
    private static final long AVATAR_LIMIT = 2L * 1024 * 1024;
    private final JdbcTemplate db;

    public WechatProfiles(JdbcTemplate db) {
        this.db = db;
    }

    public void update(MemberSessions.Member member, String nickname, MultipartFile file) {
        requireWechat(member);
        String clean = nickname == null ? null : nickname.trim();
        if (clean != null && (clean.length() > 64 || clean.codePoints().anyMatch(Character::isISOControl))) {
            throw error("INVALID_NICKNAME", "昵称最多 64 个字符，请使用可显示的文字");
        }

        if (file == null) {
            db.update("UPDATE bfyp_wechat_member SET nickname=COALESCE(?,nickname) WHERE member_id=?", clean, member.id);
            return;
        }
        if (file.isEmpty() || file.getSize() > AVATAR_LIMIT) {
            throw error("INVALID_AVATAR", "请选择 2 MB 以内的头像图片");
        }
        byte[] image;
        String type;
        try {
            image = file.getBytes();
            type = VoteMedia.contentType(new ByteArrayInputStream(image));
        } catch (IOException ex) {
            throw error("INVALID_AVATAR", "头像读取失败，请重新选择");
        }
        if (!type.startsWith("image/")) throw error("INVALID_AVATAR", "请选择图片作为头像");
        db.update("UPDATE bfyp_wechat_member SET nickname=COALESCE(?,nickname),avatar_type=?,avatar=?,"
                        + "avatar_version=COALESCE(avatar_version,0)+1 WHERE member_id=?",
                clean, type, image, member.id);
    }

    public Avatar avatar(MemberSessions.Member member) {
        if (member == null || !member.wechatLinked || member.avatarVersion == null) return null;
        return db.query("SELECT avatar_type,avatar FROM bfyp_wechat_member WHERE member_id=? AND avatar IS NOT NULL",
                (rs, row) -> new Avatar(rs.getString(1), rs.getBytes(2)), member.id)
                .stream().findFirst().orElse(null);
    }

    private static void requireWechat(MemberSessions.Member member) {
        if (!member.wechatLinked) throw error("WECHAT_REQUIRED", "请先使用微信登录");
    }

    public static final class Avatar {
        public final String contentType;
        public final byte[] bytes;

        Avatar(String contentType, byte[] bytes) {
            this.contentType = contentType;
            this.bytes = bytes;
        }
    }
}
