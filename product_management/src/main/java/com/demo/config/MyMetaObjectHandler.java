package com.demo.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.demo.utils.UserContext;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 自动填充处理器
 *
 * 说明：
 * 1. 负责自动填充创建时间、修改时间
 * 2. 负责自动填充创建人、修改人
 * 3. 当前登录用户信息来自 UserContext
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    /**
     * 新增时自动填充
     *
     * 填充内容：
     * 1. createTime
     * 2. updateTime
     * 3. createBy
     * 4. updateBy
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();

        // 从当前线程上下文中取出当前登录用户 id
        Long currentUserId = UserContext.getUserId();

        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);

        // 只有在已登录场景下才会拿到 userId
        // 比如商品、分类这类受保护接口，就会自动填进去
        if (currentUserId != null) {
            this.strictInsertFill(metaObject, "createBy", Long.class, currentUserId);
            this.strictInsertFill(metaObject, "updateBy", Long.class, currentUserId);
        }
    }

    /**
     * 修改时自动填充
     *
     * 填充内容：
     * 1. updateTime
     * 2. updateBy
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());

        Long currentUserId = UserContext.getUserId();
        if (currentUserId != null) {
            this.strictUpdateFill(metaObject, "updateBy", Long.class, currentUserId);
        }
    }
}