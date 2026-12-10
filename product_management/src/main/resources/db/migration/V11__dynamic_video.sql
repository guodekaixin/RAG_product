-- 阶段G2：动态视频
ALTER TABLE dynamic_post ADD COLUMN video_url VARCHAR(500) NULL AFTER images;
