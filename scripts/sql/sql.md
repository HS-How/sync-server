### pgsql数据库初次启动执行的sql

```sql

-- 创建一个名为sync_user的用户
CREATE USER sync_user WITH PASSWORD 'zssg0914';

-- 创建sync数据库
CREATE DATABASE sync
    WITH
    OWNER = sync_user
    ENCODING = 'UTF8'
    LOCALE_PROVIDER = 'libc'
    CONNECTION LIMIT = -1
    IS_TEMPLATE = False;

```
- 中间要使用脚本的方式切换数据库
```sql

-- Table: public.npc_project

-- DROP TABLE IF EXISTS public.npc_project;

CREATE TABLE IF NOT EXISTS public.npc_project
(
    id integer NOT NULL GENERATED ALWAYS AS IDENTITY ( INCREMENT 1 START 1 MINVALUE 1 MAXVALUE 2147483647 CACHE 1 ),
    project_id character varying(1024) COLLATE pg_catalog."default",
    index character varying(1024) COLLATE pg_catalog."default",
    last_update_time timestamp with time zone,
    create_time timestamp with time zone,
    alias character varying(512) COLLATE pg_catalog."default",
    root_path text COLLATE pg_catalog."default",
    size bigint,
    CONSTRAINT npc_project_pkey PRIMARY KEY (id)
)

TABLESPACE pg_default;

ALTER TABLE IF EXISTS public.npc_project
    OWNER to postgres;
```