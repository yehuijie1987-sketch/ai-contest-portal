-- team.sql 之后执行一次。保留所有历史报名、账号、邀请与作品关联。
ALTER TABLE biz_contest_event ADD roster_policy JSON NULL;
ALTER TABLE biz_team ADD details JSON NULL, ADD roster_version INT NOT NULL DEFAULT 0;
ALTER TABLE biz_contest_confirm ADD class_name VARCHAR(100) DEFAULT '', ADD email VARCHAR(128) DEFAULT '';
CREATE TABLE biz_roster_request (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, school_id BIGINT NOT NULL,contest_id BIGINT NOT NULL,
 owner_id BIGINT NOT NULL, team_id BIGINT, state VARCHAR(12) NOT NULL,
 content JSON NOT NULL, note VARCHAR(255) DEFAULT '', reviewer BIGINT, updated DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY owner_idx(school_id,contest_id,owner_id,id), KEY review_idx(school_id,contest_id,state,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_roster_activation (
 user_id BIGINT PRIMARY KEY, school_id BIGINT NOT NULL,contest_id BIGINT NOT NULL,
 digest CHAR(64) UNIQUE, expires DATETIME
) ENGINE=InnoDB;
