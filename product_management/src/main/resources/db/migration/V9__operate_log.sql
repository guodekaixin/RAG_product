-- 阶段E1：后台操作日志
CREATE TABLE IF NOT EXISTS operate_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT,
    username VARCHAR(50),
    module VARCHAR(50),
    action VARCHAR(100),
    method VARCHAR(10),
    uri VARCHAR(255),
    ip VARCHAR(64),
    params VARCHAR(1000),
    status INT,
    cost_ms BIGINT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_log_time (create_time),
    KEY idx_log_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作日志';
