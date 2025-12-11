-- 删除已存在的表
DROP TABLE IF EXISTS public.npc_project;
DROP TABLE IF EXISTS public.npc_sync;
DROP TABLE IF EXISTS public.npc_notification_service;

-- 创建 npc_project 表
CREATE TABLE IF NOT EXISTS public.npc_project (
    id SERIAL PRIMARY KEY,
    project_id VARCHAR(255) NOT NULL,
    index VARCHAR(1024),
    last_update_time TIMESTAMP WITH TIME ZONE,
    create_time TIMESTAMP WITH TIME ZONE,
    alias VARCHAR(512),
    root_path TEXT,
    size BIGINT,
    status INT
);

-- 创建 npc_sync 表
CREATE TABLE IF NOT EXISTS public.npc_sync (
    id SERIAL PRIMARY KEY,
    enterprise_id VARCHAR(255),
    user_id VARCHAR(255),
    project_id VARCHAR(255),
    project_name VARCHAR(1024),
    project_type INT
);

-- 创建 npc_notification_service 表
CREATE TABLE IF NOT EXISTS public.npc_notification_service (
    id SERIAL PRIMARY KEY,
    unique_id VARCHAR(255) NOT NULL,
    https BOOLEAN NOT NULL DEFAULT FALSE,
    address VARCHAR(255) NOT NULL,
    port INTEGER NOT NULL,
    notification_type INTEGER NOT NULL,
    notification_status INTEGER NOT NULL DEFAULT 1
);


-- -- 创建 user 表
-- CREATE TABLE IF NOT EXISTS public.user (
--     id SERIAL PRIMARY KEY,
--     name VARCHAR(255)
-- );

-- -- 创建 npc_file 表
-- CREATE TABLE IF NOT EXISTS public.npc_file (
--     file_id VARCHAR(255) PRIMARY KEY,
--     file_name VARCHAR(255),
--     file_path TEXT,
--     file_alias VARCHAR(255),
--     file_type VARCHAR(50),
--     type INT,
--     file_size BIGINT
-- );

-- -- 创建 npc_config 表
-- CREATE TABLE IF NOT EXISTS public.npc_config (
--     id SERIAL PRIMARY KEY,
--     config_key VARCHAR(255),
--     config_value TEXT,
--     remark TEXT
-- );
