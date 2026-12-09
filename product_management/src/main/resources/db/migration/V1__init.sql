-- V1 初始表结构（幂等：IF NOT EXISTS，可对已有库“收编”而不破坏数据）
CREATE TABLE IF NOT EXISTS category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL,
  sort INT NOT NULL DEFAULT 0,
  status INT NOT NULL DEFAULT 1,
  create_time DATETIME NULL,
  update_time DATETIME NULL,
  create_by BIGINT NULL,
  update_by BIGINT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS product (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  status INT NOT NULL DEFAULT 1,
  category_id BIGINT NOT NULL,
  image_url VARCHAR(255) NULL,
  description VARCHAR(255) NULL,
  create_time DATETIME NULL,
  update_time DATETIME NULL,
  create_by BIGINT NULL,
  update_by BIGINT NULL,
  KEY idx_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(100) NOT NULL,
  nickname VARCHAR(50) NOT NULL,
  phone VARCHAR(20) NULL,
  status INT NOT NULL DEFAULT 1,
  role_code VARCHAR(20) NOT NULL DEFAULT 'USER',
  create_time DATETIME NULL,
  update_time DATETIME NULL,
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS product_rag_doc (
  product_id BIGINT PRIMARY KEY,
  source_text TEXT NOT NULL,
  source_hash VARCHAR(64) NOT NULL,
  visibility_scope VARCHAR(20) NOT NULL DEFAULT 'PUBLIC',
  sync_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  embedding_model VARCHAR(64) NULL,
  qdrant_point_id VARCHAR(64) NULL,
  last_synced_at DATETIME NULL,
  last_error VARCHAR(500) NULL,
  created_at DATETIME NULL,
  updated_at DATETIME NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
