-- 阶段G1：个人资料字段
ALTER TABLE sys_user
    ADD COLUMN avatar VARCHAR(255) NULL AFTER phone,
    ADD COLUMN email VARCHAR(100) NULL AFTER avatar;
