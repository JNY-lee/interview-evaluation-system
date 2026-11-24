-- 用户管理系统数据库初始化脚本（本机 MySQL）
-- 使用方式：mysql -u root -p < init.sql

CREATE DATABASE IF NOT EXISTS user_management_system
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE user_management_system;

CREATE TABLE IF NOT EXISTS users (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,
    email      VARCHAR(100) UNIQUE,
    role       INT          NOT NULL DEFAULT 2 COMMENT '1=管理员，2=普通用户',
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 初始管理员账号（登录用 admin / admin）
INSERT INTO users (username, password, email, role)
VALUES ('admin', 'admin', 'admin@example.com', 1)
ON DUPLICATE KEY UPDATE username = username;
