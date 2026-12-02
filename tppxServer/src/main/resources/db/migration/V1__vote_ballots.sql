CREATE TABLE IF NOT EXISTS bfyp_vote_guard (
    name VARCHAR(24) PRIMARY KEY
) ENGINE=InnoDB;
INSERT IGNORE INTO bfyp_vote_guard (name) VALUES ('accounts'), ('drafts');

CREATE TABLE IF NOT EXISTS bfyp_member_session (
    token_hash BINARY(32) PRIMARY KEY,
    member_id BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    INDEX (expires_at),
    FOREIGN KEY (member_id) REFERENCES yonghu(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bfyp_poll (
    poll_id INT PRIMARY KEY,
    owner_id BIGINT NULL,
    draft_key CHAR(36) NOT NULL UNIQUE,
    description VARCHAR(1000) NOT NULL,
    max_choices SMALLINT UNSIGNED NOT NULL,
    anonymous BOOLEAN NOT NULL,
    visibility ENUM('PUBLIC', 'AFTER_VOTE', 'AFTER_CLOSE', 'OWNER') NOT NULL,
    starts_at BIGINT NULL,
    ends_at BIGINT NOT NULL,
    published_at BIGINT NULL,
    closed_at BIGINT NULL,
    INDEX (owner_id, poll_id),
    FOREIGN KEY (poll_id) REFERENCES toupiaobiaoti_info(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bfyp_ballot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    poll_id INT NOT NULL,
    member_id BIGINT NOT NULL,
    submitted_at BIGINT NOT NULL,
    UNIQUE (poll_id, member_id),
    FOREIGN KEY (poll_id) REFERENCES bfyp_poll(poll_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bfyp_ballot_choice (
    ballot_id BIGINT NOT NULL,
    option_id INT NOT NULL,
    PRIMARY KEY (ballot_id, option_id),
    FOREIGN KEY (ballot_id) REFERENCES bfyp_ballot(id),
    FOREIGN KEY (option_id) REFERENCES xuanxiang_info(id)
) ENGINE=InnoDB;
