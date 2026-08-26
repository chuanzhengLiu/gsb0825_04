### InnFlow — 民宿房态与清洁排班系统（Web）

**行业**：民宿运营
**核心功能**：

- 房态日历：可视化日历展示每间房每天的房态（空闲/已订/入住中/待清洁/维护中）
- 多渠道订单聚合：手动录入各平台订单（美团/携程/途家/线下/直客），**自动识别冲突、并发防超卖**
- 清洁排班：根据退房时间自动生成清洁任务，按负载自动分配保洁员，看板支持拖拽调整
- 清洁检查清单：每间房固定检查项（任务生成时快照），保洁员手机勾选，必检项未完成不能完工
- 房务异常上报：保洁发现设施损坏，手机拍照上报，维修闭环（待处理→维修中→已解决）
- 收入统计：按渠道/按房型/按日的入住率和收入图表
- 客人信息：入住人登记（对接公安旅业系统接口预留，Mock 受理）

**终端**：Web（响应式，店长用电脑，保洁员用手机浏览器）
**技术栈**：后端 Java 17 + Spring Boot 3 + Spring Data JPA，前端 Vue 3 + Vite + Vuetify 3 + Pinia + Vue Router + ECharts + vuedraggable，数据库 **MySQL 8**（InnoDB）

---

## 目录结构

```
backend/    Spring Boot 后端（默认端口 8089）
  db/schema-mysql.sql   MySQL 8 建库脚本（含 uk_room_night 唯一索引）
  src/main/java/com/innflow/
    entity/       JPA 实体（含 RoomNight 房晚占用表）
    repository/   JPA 仓库
    service/      业务逻辑（OrderService 冲突检测、RoomNightService 原子占用、
                  CleaningService 自动派单、CalendarService 房态推演…）
    controller/   REST 接口
    config/       Token 鉴权拦截器、跨域配置
frontend/   Vue 3 前端（Vite，默认端口 5199，/api 与 /uploads 代理到后端）
```

## 快速启动

### 数据库（MySQL 8）

```sql
CREATE DATABASE innflow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'innflow'@'%' IDENTIFIED BY 'innflow123';
GRANT ALL PRIVILEGES ON innflow.* TO 'innflow'@'%';
-- 然后执行 backend/db/schema-mysql.sql（也可不执行，JPA ddl-auto=update 会自动建表）
```

### 后端

```bash
cd backend
mvn -DskipTests package
# 默认 profile 即 mysql（application-mysql.yml，可用 MYSQL_USER/MYSQL_PASSWORD/SERVER_PORT 覆盖）
java -jar target/innflow-backend-1.0.0.jar
# 无 MySQL 的环境可用内置 H2 快速体验：
#   java -jar target/innflow-backend-1.0.0.jar --spring.profiles.active=local
```

首次启动自动写入演示数据：店长 **manager / manager123**，保洁员 **cleaner1 / cleaner123**、**cleaner2 / cleaner123**；
6 间房、3 种房型、8 项固定清洁检查项、多渠道演示订单与一条封房维护记录。

### 前端

```bash
cd frontend
npm install
npm run dev      # http://localhost:5199 （代理 /api -> http://localhost:8089）
npm run build    # 生产构建到 dist/
```

## 核心业务规则

- **房态冲突检测（双层防超卖）**：
  - 应用层预检：入住夜区间采用半开区间 `[入住日, 退房日)`，同房重叠判定为
    `已存在.checkIn < 新.checkOut 且 已存在.checkOut > 新.checkIn`；封房维护期（闭区间）同样参与校验，
    命中返回 HTTP 409 + 冲突明细，前端录单时实时预检并禁用保存。
  - 数据库层硬保证：`room_night` 房晚占用表对 `(room_id, night_date)` 建唯一索引（InnoDB）。
    订单提交/封房在同一事务内逐夜**原子插入**占用行；即使多个渠道并发同时录入同房同夜
    （预检都通过），也只有一个事务能提交，其余触发 duplicate-key 后转成 409 并整体回滚。
    取消订单/结束封房释放对应房晚，同房同夜立即可再订。
    已实测：20 路并发抢同房同段，恰好 1 单成功、19 单 409、零超卖；数据库中房晚行数与订单严格一致。
- **清洁任务**：订单确认后按退房日自动生成任务，并按“当日任务数最少、未完成总数次之”的负载均衡算法自动派单；
  店长可在看板拖拽调整日期、下拉改派负责人；保洁员手机端逐项勾选检查清单，必检项未完成不允许完工，完工后店长检查确认。
- **房态日历**：空闲/已订/入住中/待清洁/维护中五种状态由订单、封房记录、清洁任务实时推演。
- **角色权限**：店长（订单、排班、统计、基础设置）与保洁员（仅我的任务、勾选清单、上报异常）。
- **公安旅业系统接口已预留**：`PoliceSyncService`（当前 Mock 返回受理编号，上线替换为真实客户端即可）。
