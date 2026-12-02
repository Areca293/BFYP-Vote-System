package com.example.vote;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static com.example.vote.VoteRules.error;

@Service
public class VoteMedia {
    public static final int POLL_SLOT = -1;
    public static final int MAX_ATTACHMENTS = 4;
    private static final long IMAGE_LIMIT = 10L * 1024 * 1024;
    private static final long VIDEO_LIMIT = 40L * 1024 * 1024;
    private final JdbcTemplate db;
    private final Path directory;

    public VoteMedia(JdbcTemplate db,
                     @Value("${BFYP_MEDIA_DIR:src/main/resources/static/file/vote-media}") String directory) {
        this.db = db;
        this.directory = Paths.get(directory).toAbsolutePath().normalize();
    }

    public static final class Asset {
        public final String id;
        public final String kind;
        public final String contentType;
        public final long size;

        Asset(String id, String type, long size) {
            this.id = id;
            this.kind = type.startsWith("image/") ? "image" : "video";
            this.contentType = type;
            this.size = size;
        }
    }

    public static final class Download {
        public final Asset asset;
        public final Resource resource;

        Download(Asset asset, Resource resource) {
            this.asset = asset;
            this.resource = resource;
        }
    }

    static final class Attachment {
        final Asset asset;
        final int slot;

        Attachment(Asset asset, int slot) {
            this.asset = asset;
            this.slot = slot;
        }
    }

    public Asset upload(MultipartFile file, Long member) {
        if (file.isEmpty() || file.getSize() > VIDEO_LIMIT) {
            throw error("INVALID_MEDIA", "请选择非空图片或 40 MB 以内的视频");
        }
        String id = UUID.randomUUID().toString();
        String type;
        try (InputStream input = file.getInputStream()) {
            type = contentType(input);
            if (type.startsWith("image/") && file.getSize() > IMAGE_LIMIT) {
                throw error("INVALID_MEDIA", "图片不能超过 10 MB");
            }
        } catch (IOException ex) {
            throw error("MEDIA_UNAVAILABLE", "无法读取文件，请重新选择");
        }
        Path path = directory.resolve(id);
        Path temporary = null;
        try {
            Files.createDirectories(directory);
            temporary = Files.createTempFile(directory, "upload-", ".tmp");
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE);
            try {
                db.update("INSERT INTO bfyp_vote_media (id,owner_id,mime_type,byte_size,created_at) VALUES (?,?,?,?,?)",
                        id, member, type, file.getSize(), System.currentTimeMillis());
            } catch (RuntimeException ex) {
                Files.deleteIfExists(path);
                throw ex;
            }
        } catch (IOException ex) {
            throw error("MEDIA_UNAVAILABLE", "媒体文件保存失败，请重试");
        } finally {
            if (temporary != null && Files.exists(temporary)) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // Temporary paths are never used by download routes.
                }
            }
        }
        return new Asset(id, type, file.getSize());
    }

    static String contentType(InputStream input) throws IOException {
        byte[] prefix = new byte[16];
        int length = 0;
        while (length < prefix.length) {
            int read = input.read(prefix, length, prefix.length - length);
            if (read < 0) break;
            length += read;
        }
        if (length >= 4 && (prefix[0] & 255) == 255 && (prefix[1] & 255) == 216 && (prefix[2] & 255) == 255) {
            return "image/jpeg";
        }
        if (length >= 8 && (prefix[0] & 255) == 137 && "PNG\r\n\u001a\n".equals(tag(prefix, 1, 7))) return "image/png";
        if (length >= 12 && "RIFF".equals(tag(prefix, 0, 4)) && "WEBP".equals(tag(prefix, 8, 4))) return "image/webp";
        if (length == 16 && "ftyp".equals(tag(prefix, 4, 4))) {
            String brand = tag(prefix, 8, 4);
            if (brand.matches("isom|iso[2-9]|mp4[12]|avc1|M4V |MSNV")) return "video/mp4";
        }
        throw error("INVALID_MEDIA", "支持 JPEG、PNG、WebP 图片与 MP4 视频");
    }

    private static String tag(byte[] bytes, int position, int length) {
        return new String(bytes, position, length, StandardCharsets.US_ASCII);
    }

    public Download download(String id, Long member, boolean admin) {
        if (!validId(id)) throw error("MEDIA_NOT_FOUND", "媒体不存在");
        List<Asset> results = db.query("SELECT m.id,m.mime_type,m.byte_size FROM bfyp_vote_media m WHERE m.id=? "
                        + "AND (? OR m.owner_id=? OR EXISTS (SELECT 1 FROM bfyp_poll_media a "
                        + "JOIN bfyp_poll p ON p.poll_id=a.poll_id LEFT JOIN bfyp_removed_poll r ON r.poll_id=p.poll_id "
                        + "WHERE a.media_id=m.id AND p.published_at IS NOT NULL AND r.poll_id IS NULL) "
                        + "OR EXISTS (SELECT 1 FROM bfyp_poll_media a JOIN bfyp_poll p ON p.poll_id=a.poll_id "
                        + "WHERE a.media_id=m.id AND p.owner_id=?))",
                (rs, row) -> asset(rs), id, admin, member, member);
        Path path = directory.resolve(id);
        if (results.isEmpty() || !Files.isRegularFile(path)) throw error("MEDIA_NOT_FOUND", "媒体不存在");
        return new Download(results.get(0), new FileSystemResource(path.toFile()));
    }

    List<Attachment> list(int pollId) {
        return db.query("SELECT m.id,m.mime_type,m.byte_size,a.option_slot FROM bfyp_poll_media a "
                        + "JOIN bfyp_vote_media m ON m.id=a.media_id WHERE a.poll_id=? ORDER BY a.option_slot,a.position",
                (rs, row) -> new Attachment(asset(rs), rs.getInt("option_slot")), pollId);
    }

    void replace(int pollId, VoteRules.Draft draft, Long member, boolean admin) {
        List<String> files = draft.mediaIds == null ? Collections.emptyList() : draft.mediaIds;
        List<String> options = draft.optionMediaIds == null ? Collections.emptyList() : draft.optionMediaIds;
        if (files.size() > MAX_ATTACHMENTS || (!options.isEmpty() && options.size() != draft.options.size())
                || new HashSet<>(files).size() != files.size()) {
            throw error("INVALID_MEDIA", "投票最多 4 个附件，每个选项可添加 1 个附件");
        }
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            requireAttachment(files.get(i), pollId, member, admin);
            rows.add(new Object[]{pollId, POLL_SLOT, i, files.get(i)});
        }
        for (int i = 0; i < options.size(); i++) {
            String id = options.get(i);
            if (id == null) continue;
            requireAttachment(id, pollId, member, admin);
            rows.add(new Object[]{pollId, i, 0, id});
        }
        db.update("DELETE FROM bfyp_poll_media WHERE poll_id=?", pollId);
        if (!rows.isEmpty()) {
            db.batchUpdate("INSERT INTO bfyp_poll_media (poll_id,option_slot,position,media_id) VALUES (?,?,?,?)", rows);
        }
    }

    private void requireAttachment(String id, int poll, Long member, boolean admin) {
        if (!validId(id) || db.queryForObject("SELECT COUNT(*) FROM bfyp_vote_media m WHERE m.id=? "
                        + "AND (? OR m.owner_id=? OR EXISTS (SELECT 1 FROM bfyp_poll_media a WHERE a.poll_id=? "
                        + "AND a.media_id=m.id))", Long.class, id, admin, member, poll) == 0) {
            throw error("INVALID_MEDIA", "附件不存在或无权使用");
        }
    }

    private static Asset asset(ResultSet rs) throws SQLException {
        return new Asset(rs.getString("id"), rs.getString("mime_type"), rs.getLong("byte_size"));
    }

    private static boolean validId(String id) {
        return id != null && id.matches("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}");
    }
}
