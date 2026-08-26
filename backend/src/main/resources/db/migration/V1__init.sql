-- InnFlow 民宿房态与清洁排班系统 初始化脚本 (MySQL 8)

CREATE TABLE room (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    name          VARCHAR(64) NOT NULL COMMENT '房间名/门牌号',
    room_type     VARCHAR(64) NOT NULL COMMENT '房型',
    price_per_night DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '标准每晚价格',
    maintenance   TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '是否维护中',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间';

CREATE TABLE guest (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    name          VARCHAR(64) NOT NULL COMMENT '入住人姓名',
    id_card       VARCHAR(64) NOT NULL COMMENT '证件号',
    phone         VARCHAR(32) NULL,
    reported_to_ps TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已上报公安旅业系统',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客人';

CREATE TABLE booking (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    room_id       BIGINT      NOT NULL,
    channel       VARCHAR(16) NOT NULL COMMENT '渠道: MEITUAN/CTRIP/TUJIA/OFFLINE',
    channel_order_no VARCHAR(64) NULL COMMENT '渠道订单号',
    guest_name    VARCHAR(64) NOT NULL,
    guest_phone   VARCHAR(32) NULL,
    check_in      DATE        NOT NULL COMMENT '入住日期',
    check_out     DATE        NOT NULL COMMENT '退房日期(不含当天)',
    amount        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '订单金额',
    status        VARCHAR(16) NOT NULL DEFAULT 'BOOKED' COMMENT 'BOOKED/CHECKED_IN/CHECKED_OUT/CANCELLED',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_booking_room_dates (room_id, check_in, check_out),
    CONSTRAINT fk_booking_room FOREIGN KEY (room_id) REFERENCES room(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单';

CREATE TABLE cleaner (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    name          VARCHAR(64) NOT NULL,
    phone         VARCHAR(32) NULL,
    active        TINYINT(1)  NOT NULL DEFAULT 1,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保洁员';

CREATE TABLE cleaning_task (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    room_id       BIGINT      NOT NULL,
    booking_id    BIGINT      NULL COMMENT '触发该任务的退房订单',
    cleaner_id    BIGINT      NULL,
    scheduled_date DATE       NOT NULL COMMENT '清洁日期(退房日)',
    status        VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/IN_PROGRESS/DONE',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at  DATETIME    NULL,
    PRIMARY KEY (id),
    KEY idx_task_date (scheduled_date),
    KEY idx_task_room (room_id),
    CONSTRAINT fk_task_room FOREIGN KEY (room_id) REFERENCES room(id),
    CONSTRAINT fk_task_cleaner FOREIGN KEY (cleaner_id) REFERENCES cleaner(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁任务';

CREATE TABLE checklist_item (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    task_id       BIGINT      NOT NULL,
    content       VARCHAR(128) NOT NULL COMMENT '检查项',
    checked       TINYINT(1)  NOT NULL DEFAULT 0,
    sort_order    INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_item_task (task_id),
    CONSTRAINT fk_item_task FOREIGN KEY (task_id) REFERENCES cleaning_task(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁检查项';

CREATE TABLE issue_report (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    room_id       BIGINT      NOT NULL,
    reporter      VARCHAR(64) NULL COMMENT '上报人(保洁员)',
    description   VARCHAR(512) NOT NULL,
    photo_path    VARCHAR(256) NULL,
    status        VARCHAR(16) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/NOTIFIED/RESOLVED',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at   DATETIME    NULL,
    PRIMARY KEY (id),
    KEY idx_issue_room (room_id),
    CONSTRAINT fk_issue_room FOREIGN KEY (room_id) REFERENCES room(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房务异常上报';
