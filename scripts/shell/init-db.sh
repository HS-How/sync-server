#!/bin/bash

set -e

# 创建用户
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE USER sync_user WITH PASSWORD 'zssg0914';
    CREATE USER code_service_user WITH PASSWORD 'Zssg0914';
EOSQL

# 创建数据库
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE DATABASE sync
    WITH
    OWNER = sync_user
    ENCODING = 'UTF8'
    LOCALE_PROVIDER = 'libc'
    CONNECTION LIMIT = -1
    IS_TEMPLATE = False;

    CREATE DATABASE npctor
    WITH
    OWNER = code_service_user
    ENCODING = 'UTF8'
    LOCALE_PROVIDER = 'libc'
    CONNECTION LIMIT = -1
    IS_TEMPLATE = False;
EOSQL


# 切换到 sync 数据库并创建表
# PGPASSWORD=$POSTGRES_PASSWORD psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" -d sync <<-EOSQL
#     CREATE TABLE IF NOT EXISTS public.npc_project
#     (
#         id integer NOT NULL GENERATED ALWAYS AS IDENTITY ( INCREMENT 1 START 1 MINVALUE 1 MAXVALUE 2147483647 CACHE 1 ),
#         project_id character varying(1024) COLLATE pg_catalog."default",
#         index character varying(1024) COLLATE pg_catalog."default",
#         last_update_time timestamp with time zone,
#         create_time timestamp with time zone,
#         alias character varying(512) COLLATE pg_catalog."default",
#         root_path text COLLATE pg_catalog."default",
#         size bigint,
#         CONSTRAINT npc_project_pkey PRIMARY KEY (id)
#     )
#     TABLESPACE pg_default;

#     ALTER TABLE IF EXISTS public.npc_project
#         OWNER to sync_user;
# EOSQL