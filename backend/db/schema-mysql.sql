-- =============================================================
-- InnFlow 民宿房态与清洁排班系统 - MySQL 8 建库脚本
-- 字符集 utf8mb4。应用首次启动也可通过 JPA 自动建表（ddl-auto=update），
-- 本脚本用于生产环境手动初始化。演示账号由应用启动时自动写入。
-- =============================================================

CREATE DATABASE IF NOT EXISTS innflow
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE innflow;

-- 员工/账号（店长 MANAGER、保洁员 CLEANER）
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
    real_name   VARCHAR(50)  COMMENT '姓名',
    role        VARCHAR(20)  NOT NULL COMMENT 'MANAGER/CLEANER',
    phone       VARCHAR(20)  COMMENT '手机号',
    active      TINYINT(1)   NOT NULL DEFAULT 1,
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- 房型
CREATE TABLE IF NOT EXISTS room_type (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50)  NOT NULL COMMENT '房型名称',
    base_price  DECIMAL(10,2) NOT NULL COMMENT '基准房价',
    description VARCHAR(255),
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房型';

-- 房间
CREATE TABLE IF NOT EXISTS room (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    room_no      VARCHAR(20) NOT NULL COMMENT '房号',
    name         VARCHAR(50) COMMENT '房间名称',
    room_type_id BIGINT      NOT NULL,
    floor        INT         COMMENT '楼层',
    capacity     INT         COMMENT '可住人数',
    description  VARCHAR(255),
    active       TINYINT(1)  NOT NULL DEFAULT 1,
    created_at   DATETIME    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_no (room_no),
    KEY idx_room_type (room_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间';

-- 封房维护记录（维护期参与房态冲突检测，闭区间）
CREATE TABLE IF NOT EXISTS maintenance (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    room_id     BIGINT      NOT NULL,
    start_date  DATE        NOT NULL COMMENT '维护开始日（含）',
    end_date    DATE        NOT NULL COMMENT '维护结束日（含）',
    reason      VARCHAR(255) COMMENT '维护原因',
    active      TINYINT(1)  NOT NULL DEFAULT 1,
    created_by  BIGINT,
    created_at  DATETIME    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_maint_room_date (room_id, start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='封房维护';

-- 多渠道订单
CREATE TABLE IF NOT EXISTS orders (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    order_no         VARCHAR(40)  NOT NULL COMMENT '内部订单号',
    channel          VARCHAR(20)  NOT NULL COMMENT 'MEITUAN/CTRIP/TUJIA/OFFLINE/DIRECT',
    channel_order_no VARCHAR(64)  COMMENT '平台订单号',
    room_id          BIGINT       NOT NULL,
    guest_name       VARCHAR(50)  COMMENT '客人姓名',
    guest_phone      VARCHAR(20)  COMMENT '客人电话',
    check_in_date    DATE         NOT NULL COMMENT '入住日（夜区间起点，含）',
    check_out_date   DATE         NOT NULL COMMENT '退房日（夜区间终点，不含）',
    status           VARCHAR(20)  NOT NULL DEFAULT 'CONFIRMED'
                     COMMENT 'CONFIRMED/CHECKED_IN/CHECKED_OUT/CANCELLED',
    amount           DECIMAL(10,2) COMMENT '订单金额',
    remark           VARCHAR(255),
    created_by       BIGINT,
    created_at       DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_order_room_dates (room_id, check_in_date, check_out_date),
    KEY idx_order_status (status),
    KEY idx_order_channel (channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单';

-- 入住人登记（预留公安旅业系统推送）
CREATE TABLE IF NOT EXISTS guest (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    order_id         BIGINT      NOT NULL,
    name             VARCHAR(50) NOT NULL,
    phone            VARCHAR(20),
    id_card          VARCHAR(30) COMMENT '身份证号',
    gender           VARCHAR(2)  COMMENT 'M/F',
    is_primary       TINYINT(1)  NOT NULL DEFAULT 1,
    check_in_time    DATETIME,
    check_out_time   DATETIME,
    police_synced    TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '是否已推送旅业系统',
    police_sync_msg  VARCHAR(255),
    created_at       DATETIME    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_guest_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入住人登记';

-- 清洁任务（退房自动生成 + 自动派单）
CREATE TABLE IF NOT EXISTS cleaning_task (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    task_no      VARCHAR(40) NOT NULL,
    room_id      BIGINT      NOT NULL,
    order_id     BIGINT      COMMENT '关联订单（退客清洁）',
    task_date    DATE        NOT NULL COMMENT '计划清洁日期',
    assignee_id  BIGINT      COMMENT '负责保洁员 sys_user.id',
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                 COMMENT 'PENDING/ASSIGNED/IN_PROGRESS/DONE/INSPECTED/CANCELLED',
    priority     INT         NOT NULL DEFAULT 0,
    remark       VARCHAR(255),
    finished_at  DATETIME,
    created_at   DATETIME    DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_task_no (task_no),
    KEY idx_task_date (task_date),
    KEY idx_task_assignee_date (assignee_id, task_date),
    KEY idx_task_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁任务';

-- 清洁检查项模板（room_type_id 为空=全房型通用固定项）
CREATE TABLE IF NOT EXISTS checklist_template (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100) NOT NULL,
    room_type_id BIGINT       COMMENT '空=通用',
    sort_order   INT          DEFAULT 0,
    required     TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '必检项',
    active       TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁检查项模板';

-- 清洁任务检查项实例
CREATE TABLE IF NOT EXISTS checklist_item (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    task_id      BIGINT       NOT NULL,
    template_id  BIGINT,
    name         VARCHAR(100) NOT NULL,
    sort_order   INT          DEFAULT 0,
    required     TINYINT(1)   NOT NULL DEFAULT 1,
    checked      TINYINT(1)   NOT NULL DEFAULT 0,
    checked_at   DATETIME,
    checked_by   BIGINT,
    remark       VARCHAR(255),
    PRIMARY KEY (id),
    KEY idx_item_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁检查项实例';

-- 房务异常上报
CREATE TABLE IF NOT EXISTS exception_report (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    report_no         VARCHAR(40)  NOT NULL,
    room_id           BIGINT       NOT NULL,
    reporter_id       BIGINT       NOT NULL,
    task_id           BIGINT,
    title             VARCHAR(100),
    description       VARCHAR(500) NOT NULL,
    severity          VARCHAR(10)  DEFAULT 'MEDIUM' COMMENT 'LOW/MEDIUM/HIGH',
    status            VARCHAR(20)  NOT NULL DEFAULT 'OPEN'
                      COMMENT 'OPEN/REPAIRING/RESOLVED',
    resolution_remark VARCHAR(255),
    resolved_at       DATETIME,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_report_no (report_no),
    KEY idx_exception_status (status),
    KEY idx_exception_room (room_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房务异常上报';

-- 房晚占用（并发防超卖的最终硬保证）：一间房一个自然夜最多一条记录。
-- 订单写入/维护封房时在同一事务内逐夜插入本记录；并发重复预订触发唯一键冲突并整体回滚。
CREATE TABLE IF NOT EXISTS room_night (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    room_id     BIGINT      NOT NULL COMMENT '房间',
    night_date  DATE        NOT NULL COMMENT '占用夜（该夜=当日入住，次日离店）',
    source_type VARCHAR(20) NOT NULL COMMENT 'ORDER=订单占用 / MAINTENANCE=封房维护',
    ref_id      BIGINT      NOT NULL COMMENT 'orders.id 或 maintenance.id',
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_night (room_id, night_date),
    KEY idx_night_ref (source_type, ref_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房晚占用（防超卖唯一约束）';

-- 异常照片
CREATE TABLE IF NOT EXISTS exception_photo (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    exception_id BIGINT       NOT NULL,
    url          VARCHAR(255) NOT NULL,
    created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_photo_exception (exception_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常照片';
