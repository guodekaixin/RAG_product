-- 阶段A1：分类层级 + 商品富字段 + 商品偏好表
-- 说明：保留 1=上架/启用 的现有语义；agri 数据导入时把 0→1 翻转。

-- 1) 分类：描述 + 父子层级
ALTER TABLE category ADD COLUMN description VARCHAR(255) NULL AFTER name;
ALTER TABLE category ADD COLUMN parent_id BIGINT NOT NULL DEFAULT 0 AFTER description;
ALTER TABLE category ADD COLUMN level TINYINT NOT NULL DEFAULT 1 AFTER parent_id;
CREATE INDEX idx_category_parent ON category (parent_id);

-- 2) 商品：富字段（农产品/电商通用）
ALTER TABLE product
    ADD COLUMN unit VARCHAR(20) NOT NULL DEFAULT '件' AFTER stock,
    ADD COLUMN condition_grade TINYINT DEFAULT 1 AFTER unit,
    ADD COLUMN origin VARCHAR(100) NULL AFTER description,
    ADD COLUMN specification VARCHAR(100) NULL AFTER origin,
    ADD COLUMN shelf_life VARCHAR(100) NULL AFTER specification,
    ADD COLUMN shipping_place VARCHAR(100) NULL AFTER shelf_life,
    ADD COLUMN shipping_desc VARCHAR(300) NULL AFTER shipping_place,
    ADD COLUMN images_json TEXT NULL AFTER shipping_desc,
    ADD COLUMN owner_user_id BIGINT NULL AFTER images_json,
    ADD COLUMN view_count INT NOT NULL DEFAULT 0 AFTER owner_user_id,
    ADD COLUMN want_count INT NOT NULL DEFAULT 0 AFTER view_count,
    ADD COLUMN collect_count INT NOT NULL DEFAULT 0 AFTER want_count,
    ADD COLUMN like_count INT NOT NULL DEFAULT 0 AFTER collect_count,
    ADD COLUMN deleted TINYINT NOT NULL DEFAULT 0 AFTER like_count;

-- 描述改 TEXT，容纳较长详情
ALTER TABLE product MODIFY COLUMN description TEXT NULL;

-- 3) 商品偏好：浏览历史
CREATE TABLE IF NOT EXISTS product_browse_history (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '浏览记录ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    browse_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '浏览时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (id),
    KEY idx_user_browse_time (user_id, browse_time),
    KEY idx_user_product_time (user_id, product_id, browse_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品浏览历史';

-- 4) 商品偏好：互动（想要/收藏/点赞）
CREATE TABLE IF NOT EXISTS interaction (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '互动ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    type VARCHAR(20) NOT NULL COMMENT 'WANT/COLLECT/LIKE',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    PRIMARY KEY (id),
    KEY idx_user_product_type (user_id, product_id, type),
    KEY idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品互动';
