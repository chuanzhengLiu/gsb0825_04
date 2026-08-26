-- InnFlow 数据库 schema
SET NAMES utf8mb4;

-- 房型表
CREATE TABLE IF NOT EXISTS room_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(64) NOT NULL COMMENT '房型名称',
    description VARCHAR(255) COMMENT '描述',
    base_price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '基础房价',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房型表';

-- 房间表
CREATE TABLE IF NOT EXISTS room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_number VARCHAR(32) NOT NULL COMMENT '房号',
    name VARCHAR(64) NOT NULL COMMENT '房间名称',
    room_type_id BIGINT NOT NULL COMMENT '房型ID',
    floor VARCHAR(16) COMMENT '楼层',
    checklist_template_id BIGINT COMMENT '关联检查清单模板ID',
    active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_room_number (room_number),
    KEY idx_room_type (room_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间表';

-- 保洁员表
CREATE TABLE IF NOT EXISTS cleaner (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(64) NOT NULL COMMENT '姓名',
    phone VARCHAR(32) COMMENT '手机号',
    color VARCHAR(16) DEFAULT '#1976d2' COMMENT '排班显示颜色',
    active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否在职',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保洁员表';

-- 订单表
CREATE TABLE IF NOT EXISTS booking (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL COMMENT '订单号',
    room_id BIGINT NOT NULL COMMENT '房间ID',
    channel VARCHAR(32) NOT NULL COMMENT '渠道: MEITUAN/CTRIP/TUJIA/OFFLINE/OTHER',
    guest_name VARCHAR(64) COMMENT '客人姓名',
    guest_phone VARCHAR(32) COMMENT '客人电话',
    id_card VARCHAR(64) COMMENT '身份证号(公安旅业对接预留)',
    check_in_date DATE NOT NULL COMMENT '入住日期',
    check_out_date DATE NOT NULL COMMENT '退房日期',
    status VARCHAR(32) NOT NULL DEFAULT 'CONFIRMED' COMMENT '状态: CONFIRMED/CHECKED_IN/CHECKED_OUT/CANCELLED',
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '订单金额',
    note VARCHAR(500) COMMENT '备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_booking_room (room_id),
    KEY idx_booking_dates (check_in_date, check_out_date),
    KEY idx_booking_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 占房夜表：每间房每个入住夜一条记录，唯一约束原子防超卖
CREATE TABLE IF NOT EXISTS booking_night (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL COMMENT '房间ID',
    night_date DATE NOT NULL COMMENT '入住夜(入住日含，退房日不含)',
    booking_id BIGINT NOT NULL COMMENT '订单ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_room_night (room_id, night_date),
    KEY idx_bn_booking (booking_id),
    KEY idx_bn_date (night_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='占房夜表(原子防超卖)';

-- 清洁任务表
CREATE TABLE IF NOT EXISTS cleaning_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL COMMENT '任务编号',
    room_id BIGINT NOT NULL COMMENT '房间ID',
    booking_id BIGINT COMMENT '关联订单ID',
    cleaner_id BIGINT COMMENT '分配保洁员ID',
    scheduled_date DATE NOT NULL COMMENT '计划清洁日期',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING/ASSIGNED/IN_PROGRESS/COMPLETED',
    notes VARCHAR(500) COMMENT '备注',
    completed_at DATETIME COMMENT '完成时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_task_no (task_no),
    KEY idx_task_room (room_id),
    KEY idx_task_cleaner (cleaner_id),
    KEY idx_task_date (scheduled_date),
    KEY idx_task_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁任务表';

-- 检查清单模板表
CREATE TABLE IF NOT EXISTS checklist_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(64) NOT NULL COMMENT '模板名称',
    room_type_id BIGINT COMMENT '房型ID(空表示通用模板)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检查清单模板表';

-- 检查项表(模板条目)
CREATE TABLE IF NOT EXISTS checklist_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_id BIGINT NOT NULL COMMENT '模板ID',
    content VARCHAR(255) NOT NULL COMMENT '检查项内容',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检查项表';

-- 清洁检查清单实例表
CREATE TABLE IF NOT EXISTS cleaning_checklist (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT NOT NULL COMMENT '清洁任务ID',
    template_id BIGINT COMMENT '模板ID',
    completed TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否全部完成',
    completed_at DATETIME COMMENT '完成时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_checklist_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁检查清单实例表';

-- 检查清单项勾选记录表
CREATE TABLE IF NOT EXISTS cleaning_checklist_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    checklist_id BIGINT NOT NULL COMMENT '清单实例ID',
    item_id BIGINT COMMENT '模板检查项ID',
    content VARCHAR(255) NOT NULL COMMENT '检查项内容快照',
    checked TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否勾选',
    checked_at DATETIME COMMENT '勾选时间',
    sort_order INT NOT NULL DEFAULT 0,
    KEY idx_ci_checklist (checklist_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检查清单项勾选记录表';

-- 房务异常上报表
CREATE TABLE IF NOT EXISTS room_exception (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL COMMENT '房间ID',
    task_id BIGINT COMMENT '关联清洁任务ID',
    cleaner_id BIGINT COMMENT '上报保洁员ID',
    type VARCHAR(32) NOT NULL COMMENT '异常类型: PLUMBING/ELECTRICAL/FURNITURE/APPLIANCE/CLEANLINESS/OTHER',
    description VARCHAR(1000) NOT NULL COMMENT '异常描述',
    photo_url VARCHAR(500) COMMENT '照片URL',
    status VARCHAR(32) NOT NULL DEFAULT 'REPORTED' COMMENT '状态: REPORTED/PROCESSING/RESOLVED',
    resolution VARCHAR(1000) COMMENT '处理结果',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at DATETIME COMMENT '解决时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_exc_room (room_id),
    KEY idx_exc_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房务异常上报表';

-- 客人信息表(公安旅业系统对接预留)
CREATE TABLE IF NOT EXISTS guest (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    booking_id BIGINT COMMENT '关联订单ID',
    name VARCHAR(64) NOT NULL COMMENT '姓名',
    phone VARCHAR(32) COMMENT '电话',
    id_card VARCHAR(64) COMMENT '身份证号',
    gender VARCHAR(16) COMMENT '性别',
    check_in_time DATETIME COMMENT '实际入住时间',
    check_out_time DATETIME COMMENT '实际退房时间',
    synced_to_police TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已同步公安旅业系统(预留)',
    note VARCHAR(500) COMMENT '备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_guest_booking (booking_id),
    KEY idx_guest_idcard (id_card)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客人信息表';

-- 房间维护记录表(维护中状态)
CREATE TABLE IF NOT EXISTS room_maintenance (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL COMMENT '房间ID',
    start_date DATE NOT NULL COMMENT '维护开始日期',
    end_date DATE NOT NULL COMMENT '维护结束日期',
    reason VARCHAR(500) COMMENT '维护原因',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_maint_room (room_id),
    KEY idx_maint_dates (start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间维护记录表';

-- 维修工单表(异常上报自动生成)
CREATE TABLE IF NOT EXISTS work_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL COMMENT '工单号',
    exception_id BIGINT COMMENT '来源异常ID',
    room_id BIGINT NOT NULL COMMENT '房间ID',
    title VARCHAR(128) NOT NULL COMMENT '工单标题',
    description VARCHAR(1000) NOT NULL COMMENT '问题描述',
    type VARCHAR(32) NOT NULL COMMENT '异常类型',
    photo_url VARCHAR(500) COMMENT '现场照片URL',
    priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM' COMMENT '优先级: LOW/MEDIUM/HIGH/URGENT',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING/ASSIGNED/IN_PROGRESS/COMPLETED/CANCELLED',
    assignee VARCHAR(64) COMMENT '维修负责人',
    contact VARCHAR(32) COMMENT '联系方式',
    reporter_id BIGINT COMMENT '上报人(保洁员)ID',
    scheduled_date DATE COMMENT '预约维修日期',
    completed_at DATETIME COMMENT '完成时间',
    resolution VARCHAR(1000) COMMENT '处理结果',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wo_no (order_no),
    KEY idx_wo_exception (exception_id),
    KEY idx_wo_room (room_id),
    KEY idx_wo_status (status),
    KEY idx_wo_priority (priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='维修工单表';
