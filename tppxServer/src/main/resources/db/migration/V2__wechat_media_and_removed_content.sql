CREATE TABLE IF NOT EXISTS bfyp_wechat_member (
    app_id VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    open_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    member_id BIGINT NOT NULL UNIQUE,
    PRIMARY KEY (app_id, open_id),
    FOREIGN KEY (member_id) REFERENCES yonghu(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bfyp_vote_media (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    owner_id BIGINT NULL,
    mime_type VARCHAR(32) CHARACTER SET ascii NOT NULL,
    byte_size BIGINT NOT NULL,
    created_at BIGINT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bfyp_poll_media (
    poll_id INT NOT NULL,
    option_slot SMALLINT NOT NULL,
    position SMALLINT UNSIGNED NOT NULL,
    media_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    PRIMARY KEY (poll_id, option_slot, position),
    FOREIGN KEY (poll_id) REFERENCES bfyp_poll(poll_id),
    FOREIGN KEY (media_id) REFERENCES bfyp_vote_media(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bfyp_removed_poll (
    poll_id INT PRIMARY KEY,
    removed_at BIGINT NOT NULL,
    FOREIGN KEY (poll_id) REFERENCES toupiaobiaoti_info(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bfyp_removed_notice (
    notice_id INT PRIMARY KEY,
    removed_at BIGINT NOT NULL,
    FOREIGN KEY (notice_id) REFERENCES xinwentongzhi_info(id)
) ENGINE=InnoDB;
