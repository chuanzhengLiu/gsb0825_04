### InnFlow — 民宿房态与清洁排班系统（Web）

**行业**：民宿运营
**核心功能**：

- 房态日历：可视化日历展示每间房每天的房态（空闲/已订/入住中/待清洁/维护中）
- 多渠道订单聚合：手动录入各平台订单（美团/携程/途家），自动识别冲突
- 清洁排班：根据退房时间自动生成清洁任务，分配给保洁员，支持拖拽调整
- 清洁检查清单：每间房固定检查项，保洁员手机勾选
- 房务异常上报：保洁发现设施损坏，拍照上报，通知维修
- 收入统计：按渠道/按房型/按月份的入住率和收入
- 客人信息：入住人登记（对接公安旅业系统接口预留）

**技术亮点**：房态冲突检测、清洁任务自动分配算法、检查清单状态追踪
**终端**：Web（响应式，店长用电脑，保洁员用手机浏览器）
**技术栈**：后端 Java + Spring Boot，前端 Vue 3 + Vuetify，数据库 MySQL 8

---

## 项目结构

```
.
├── backend/          Spring Boot 3 (Java 17) 后端
│   ├── src/main/java/com/innflow
│   │   ├── domain/        实体与枚举
│   │   ├── repository/    JPA 仓储（含冲突检测查询）
│   │   ├── service/       业务逻辑（订单/日历/清洁/收入/异常/客人）
│   │   ├── dto/           请求与响应对象
│   │   └── web/           REST 控制器与全局异常处理
│   └── src/main/resources/db/migration   Flyway 迁移与种子数据
├── frontend/         Vue 3 + Vuetify 前端（Vite 构建，Nginx 部署）
├── docker-compose.yml  单机 Docker Compose 编排（MySQL + 后端 + 前端）
└── .env.example      环境变量样例
```

## 技术栈与版本

| 层 | 技术 |
|----|------|
| 后端 | Java 17、Spring Boot 3.2、Spring Data JPA、Flyway |
| 数据库 | MySQL 8（测试用 H2） |
| 前端 | Vue 3、Vuetify 3、Vite、Pinia、Vue Router、Axios |
| 部署 | Docker Compose（单机），前端经 Nginx 反代后端 |

## 核心：房态冲突检测

冲突检测是系统核心，实现于 `BookingService`：

- **冲突定义**：同一间房，日期区间存在重叠即冲突。采用 `[checkIn, checkOut)` 左闭右开语义——退房日当天可被下一位客人入住，不算冲突。
- **判定条件**：两区间 `[a1,a2)` 与 `[b1,b2)` 重叠 ⟺ `a1 < b2 且 a2 > b1`，落在 SQL 层（`BookingRepository.findConflicts`）。
- **多渠道自动识别**：任意渠道（美团/携程/途家/线下）录入订单时，先做冲突预检并返回冲突明细；提交时后端二次校验，冲突则返回 HTTP 409 拒绝写入。
- **并发闭环**：`create` 在同一事务内先对 `room` 行加悲观写锁（`SELECT ... FOR UPDATE`），再做冲突检测与写入。同一房间的并发写事务在此串行——后到者须等先到者提交后才能拿到行锁，其冲突检测即可看到已提交订单。行锁随事务提交才释放，不存在「锁在提交前释放」的时序漏洞，且不依赖单 JVM（多线程/多实例均有效）。
- 已取消订单不参与冲突判断。

前端在“订单管理”录入弹窗中，房间与日期填写完毕即实时调用 `/api/bookings/check-conflict` 提示冲突，冲突时禁用保存按钮。

相关测试：`BookingConflictTest`（重叠拒绝、相邻允许、取消释放、非法日期）与 `BookingConcurrencyTest`（8 线程并发录入同房重叠区间，断言仅一单落库）。

## 其它关键算法

- **清洁任务自动生成与分配**（`CleaningService`）：订单置为“已退房”时，自动生成清洁日=退房日的清洁任务，并按“当日在职保洁员中已分配任务数最少者”做负载均衡分配；同时按房间固定检查项生成检查清单。看板支持拖拽改派。
- **房态计算**（`CalendarService`）：综合订单与清洁任务计算每格房态，优先级 维护中 > 待清洁 > 入住中 > 已订 > 空闲。
- **收入统计**（`RevenueService`）：按渠道/房型/月份聚合间夜与收入，跨窗口订单按重叠间夜比例分摊金额，并计算整体入住率。

## 本地开发运行

前置：JDK 17、Maven 3.9+、Node 20+、可用的 MySQL 8。

后端：

```bash
cd backend
export DB_HOST=localhost DB_PORT=3306 DB_NAME=innflow DB_USERNAME=innflow DB_PASSWORD=你的密码
mvn spring-boot:run
```

运行测试：

```bash
cd backend && mvn test
```

前端（开发模式，自动代理 /api 到 localhost:8080）：

```bash
cd frontend
npm install
npm run dev
```

## Docker Compose 一键部署（推荐）

```bash
cp .env.example .env      # 修改其中的数据库密码等
docker compose up -d --build
```

启动后访问 `http://<服务器IP>:8888`（端口由 .env 的 `WEB_PORT` 决定）。
店长用电脑访问完整功能；保洁员用手机浏览器访问，底部导航直达房态/清洁/异常。

数据库首次启动由 Flyway 自动建表并写入演示房间与保洁员数据。

## 安全与配置约定

- 所有敏感信息（数据库密码、公安接口地址等）通过环境变量注入，代码与配置文件不硬编码。
- 日志与错误信息仅包含变量名与原因，不输出密码、证件号等敏感值；客人证件号在前端列表脱敏展示。
- 公安旅业系统对接为预留接口，由 `PS_INTERFACE_ENABLED` 开关控制，默认关闭仅本地登记。

## 主要 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/calendar?from&to | 房态日历 |
| GET/POST | /api/rooms | 房间列表/新增 |
| GET | /api/bookings/check-conflict | 冲突预检 |
| POST | /api/bookings | 录入订单（冲突返回 409） |
| PATCH | /api/bookings/{id}/status | 变更订单状态（退房触发清洁任务） |
| GET | /api/cleaning/tasks?from&to | 清洁任务看板 |
| PATCH | /api/cleaning/tasks/{id}/assign | 拖拽改派 |
| PATCH | /api/cleaning/checklist/{itemId} | 勾选检查项 |
| POST | /api/issues | 异常上报（multipart，拍照上传） |
| GET | /api/revenue/summary?from&to | 收入统计 |
| POST | /api/guests | 客人登记 |
