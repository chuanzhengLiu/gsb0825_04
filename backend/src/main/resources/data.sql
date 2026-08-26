-- InnFlow 种子数据
SET NAMES utf8mb4;

-- 房型
INSERT IGNORE INTO room_type (id, name, description, base_price) VALUES
 (1, '大床房', '1.8米大床，适合2人入住', 388.00),
 (2, '双床房', '两张1.2米单人床，适合2人入住', 358.00),
 (3, '家庭套房', '一室一厅，适合3-4人家庭入住', 688.00),
 (4, '观景大床房', '带阳台观景，1.8米大床', 488.00);

-- 检查清单模板
INSERT IGNORE INTO checklist_template (id, name, room_type_id) VALUES
 (1, '标准客房清洁清单', NULL),
 (2, '家庭套房清洁清单', 3);

-- 检查项（标准清单）
INSERT IGNORE INTO checklist_item (id, template_id, content, sort_order) VALUES
 (1, 1, '更换床单被罩枕套', 1),
 (2, 1, '清理垃圾桶并更换垃圾袋', 2),
 (3, 1, '擦拭桌面、台面灰尘', 3),
 (4, 1, '清洁卫生间马桶、洗手台、淋浴间', 4),
 (5, 1, '补充洗漱用品（牙刷、牙膏、沐浴露、洗发水）', 5),
 (6, 1, '检查毛巾、浴巾是否齐全干净', 6),
 (7, 1, '拖地并检查地面无污渍', 7),
 (8, 1, '检查电视、空调、灯具正常工作', 8),
 (9, 1, '检查Wi-Fi是否正常', 9),
 (10, 1, '关好门窗、拉好窗帘', 10);

-- 检查项（家庭套房清单）
INSERT IGNORE INTO checklist_item (id, template_id, content, sort_order) VALUES
 (11, 2, '更换所有床品（主卧+次卧）', 1),
 (12, 2, '清理客厅及卧室垃圾桶', 2),
 (13, 2, '擦拭客厅、卧室家具灰尘', 3),
 (14, 2, '清洁两个卫生间', 4),
 (15, 2, '补充洗漱用品（按4人份）', 5),
 (16, 2, '检查沙发、茶几整洁', 6),
 (17, 2, '清洁厨房台面、水槽', 7),
 (18, 2, '检查冰箱内是否有遗留物品', 8),
 (19, 2, '拖地并检查地面', 9),
 (20, 2, '检查所有电器正常工作', 10);

-- 房间
INSERT IGNORE INTO room (id, room_number, name, room_type_id, floor, checklist_template_id, active) VALUES
 (1, '101', '竹影大床房', 1, '1', 1, 1),
 (2, '102', '梅香双床房', 2, '1', 1, 1),
 (3, '201', '松风观景大床房', 4, '2', 1, 1),
 (4, '202', '兰韵双床房', 2, '2', 1, 1),
 (5, '301', '荷塘家庭套房', 3, '3', 2, 1),
 (6, '302', '菊苑大床房', 1, '3', 1, 1);

-- 保洁员
INSERT IGNORE INTO cleaner (id, name, phone, color, active) VALUES
 (1, '王阿姨', '13800000001', '#1976d2', 1),
 (2, '李阿姨', '13800000002', '#388e3c', 1),
 (3, '张阿姨', '13800000003', '#f57c00', 1);

-- 为历史有效订单回填占房夜(幂等, IGNORE 跳过已存在)
INSERT IGNORE INTO booking_night (room_id, night_date, booking_id)
WITH RECURSIVE night_seq AS (
    SELECT id, room_id, check_in_date AS d, check_out_date
    FROM booking
    WHERE status IN ('CONFIRMED', 'CHECKED_IN')
    UNION ALL
    SELECT id, room_id, DATE_ADD(d, INTERVAL 1 DAY), check_out_date
    FROM night_seq
    WHERE d < DATE_SUB(check_out_date, INTERVAL 1 DAY)
)
SELECT room_id, d, id FROM night_seq;
