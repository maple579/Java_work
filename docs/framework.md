# CampusDelivery 框架设计（v0.1 草案）

- 日期：2026-12-17；更新：2026-12-18
- 状态：**D 组任务 D01–D11 已实现**（分支 `feature/D-merchant-rider`），并补充了最小 A/B/C 支撑；尚未合并 A/B/C 的完整实现
- 依据：《Java 课程设计 · 开发方案与四人分工 V1.0》

> 本文档用于统一模块边界、分层、核心对象和关键流程。D 组实现对照、运行方式与验证记录见 [D-tasks.md](D-tasks.md)。

## 1. 目标与验收主线

在一台 Windows 电脑上断开外网，同时运行本机 MySQL、一个 Java 服务端和多个 JavaFX 客户端。用**同一笔订单**串起：

```
学生下单/支付 → 商家接单/出餐 → 两名骑手抢单 → 骑手取餐/配送 → 学生确认收货/评价 → 管理员查账
```

每个关键操作都要能在数据库或日志中核对。技术栈：JDK 26、JavaFX 27、TCP Socket、Gson、MySQL 8、JDBC + HikariCP、Dijkstra、JUnit 5。

## 2. 模块与依赖

```mermaid
flowchart LR
    client["campus-client<br/>JavaFX 客户端"] --> common["campus-common<br/>实体 / DTO / 协议"]
    server["campus-server<br/>TCP 服务端 + 业务 + DAO"] --> common
    server --> algorithm["campus-algorithm<br/>图 + Dijkstra"]
    client -.->|"TCP / JSON :18888"| server
    server --> mysql[("MySQL 8.0<br/>campus_delivery")]
```

| 模块 | 职责 | 直接依赖 |
|---|---|---|
| `campus-common` | 公共实体、DTO、枚举、错误码、协议信封、JSON 工具 | Gson |
| `campus-server` | TCP 接入、会话、业务规则、事务、DAO、定时任务 | campus-common、campus-algorithm、MySQL 驱动、HikariCP、SLF4J |
| `campus-client` | 登录、四种角色页面、网络收发、地图组件 | campus-common、JavaFX |
| `campus-algorithm` | 邻接表图、Dijkstra、路径结果 | 纯 JDK，无业务依赖 |

约定：

- **客户端不连数据库、不依赖服务端代码**，只通过 Socket 收发 JSON。
- **服务端集中做权限、订单状态、事务和幂等校验**，不信客户端传来的角色和状态。
- **路径计算放在服务端**：服务端从地图表构图，客户端只请求路径并渲染。这样 `campus-algorithm` 只被 `campus-server` 依赖。
- 地图/路径计算不依赖 JavaFX；客户端地图组件只负责画布绘制和高亮。

## 3. 包结构

### campus-common

```
com.campus.delivery.common
├─ model         领域实体（User、Product、Order、OrderItem、DeliveryRecord 等）
├─ dto           请求、响应、推送的数据对象
├─ protocol      消息类型、请求/响应信封、错误码、协议常量
├─ enums         角色、账号状态、订单状态、流水业务类型等
├─ exception     业务异常
└─ util          JSON 等通用工具
```

### campus-server

```
com.campus.delivery.server
├─ ServerMain            入口（后续添加）
├─ net                   TcpServer、ClientConnection、Session、MessageDispatcher、PushService
├─ service               业务规则与事务边界：AuthService、OrderService、PaymentService、DeliveryService、ReportService 等
├─ dao                   数据访问接口（JDBC 实现在 dao 或 dao.jdbc 下）
├─ db                    HikariCP 数据源、连接与事务工具
├─ config                端口、数据库、超时等本地配置
└─ task                  定时任务（待支付超时关闭等）
```

分层调用方向：`net → service → dao → db`。`net` 不直接写 SQL；事务边界放在 `service`。

### campus-client

```
com.campus.delivery.client
├─ ClientApp             入口（后续添加）
├─ controller            登录、注册及各角色页面的 FXML 控制器
├─ network               ServerConnection、请求回调、推送监听
├─ session               当前登录会话（账号、角色、余额等）
├─ component             可复用组件：校园地图、统计图等
└─ util                  JavaFX 线程工具、格式化
```

资源目录：`resources/com/campus/delivery/client/{fxml,css,images}`。

### campus-algorithm

```
com.campus.delivery.algorithm
├─ graph                 邻接表、边、图构建
└─ path                  Dijkstra、PathResult、不可达处理
```

## 4. 核心对象（草案）

| 类别 | 对象 | 说明 |
|---|---|---|
| 用户 | `User`（抽象） | 公共账号字段：id、用户名、密码哈希、盐、角色、状态、余额 |
| | `Student` / `Admin` / `Merchant` / `Rider` | 继承 `User`，扩展各角色行为/资料；商户与骑手资料来自 `merchants`、`riders` 表 |
| 商品 | `Product`、`Category`、`CartItem` | 商品属于商家；上架、库存、图片路径；购物车按学生+商品唯一 |
| 订单 | `Order`、`OrderItem` | 订单保存状态、金额、地址快照；明细保存商品名与成交单价快照 |
| 配送 | `DeliveryRecord` | 一单一条有效配送记录：骑手、抢单/取餐/送达时间、配送费 |
| 资产 | `WalletTransaction` | 支付、退款、骑手收入等流水；订单+业务类型防重复 |
| 评价 | `Review` | 关联订单、评价对象、评分、内容 |
| 地图 | `MapNode`、`MapEdge` | 节点编号、名称、坐标；道路长度（米） |
| 日志 | `OperationLog` | 操作账号、事件、关联对象、结果和时间 |

`User` 的抽象基类用于集中公共属性并通过子类体现多态；具体继承层次与表映射在 A02 定稿。金额统一使用 `BigDecimal`，数据库使用 `DECIMAL`。

## 5. 枚举与状态机

### 核心枚举

- `Role`: `STUDENT`、`MERCHANT`、`RIDER`、`ADMIN`
- `AccountStatus`: `ENABLED`、`DISABLED`
- `OrderStatus`: `PENDING_PAYMENT`、`PENDING_ACCEPT`、`PREPARING`、`PENDING_DELIVERY`、`PENDING_PICKUP`、`DELIVERING`、`DELIVERED`、`COMPLETED`、`CANCELLED`、`REFUNDED`
- `WalletBizType`: 支付、退款、骑手收入（是否增加商家收入由 B01 定）
- `ReviewTarget`: 商家、骑手

### 订单状态

| 当前状态 | 操作人 / 动作 | 下一状态 |
|---|---|---|
| 待支付 | 学生支付成功 | 待接单 |
| 待支付 | 学生取消或系统超时关闭 | 已取消 |
| 待接单 | 商家接单 | 制作中 |
| 待接单 | 商家拒单：退款并恢复库存 | 已退款 |
| 制作中 | 商家出餐 | 待配送 |
| 待配送 | 骑手抢单成功 | 待取餐 |
| 待取餐 | 接单骑手确认取餐 | 配送中 |
| 配送中 | 接单骑手确认送达 | 已送达 |
| 已送达 | 学生确认收货并结算 | 已完成 |

规则：`已取消`、`已退款`、`已完成` 是终态；重复操作不能重复扣款、退款或修改库存；服务端统一检查角色、订单归属和当前状态。

## 6. 通信协议草案

- 本机回环地址，默认端口 **18888**，TCP。
- 一行一条 UTF-8 JSON，Gson 编解码。
- 请求：`requestId`、`type`、`data`；响应：回传 `requestId`，带 `code`、`message`、`data`；推送：`type`、`data`。
- 身份由服务端会话决定，客户端不传可信的角色/账号；断线重连后按订单号重新查询。

```json
// 请求
{"requestId":"a1b2c3","type":"ORDER_PAY","data":{"orderNo":"202612170001"}}

// 响应
{"requestId":"a1b2c3","code":"OK","message":"支付成功","data":{"orderNo":"202612170001","status":"PENDING_ACCEPT"}}

// 推送
{"type":"ORDER_STATUS_CHANGED","data":{"orderNo":"202612170001","status":"PREPARING"}}
```

### 消息类型（先按类别列出，A03 定稿）

| 类别 | 示例 |
|---|---|
| 通用 | `PING`、`PROTOCOL_VERSION` |
| 认证 | `AUTH_REGISTER`、`AUTH_LOGIN`、`AUTH_LOGOUT` |
| 学生 | `STORE_LIST`、`PRODUCT_LIST`、`CART_*`、`ADDRESS_*`、`ORDER_CREATE`、`ORDER_PAY`、`ORDER_CANCEL`、`ORDER_LIST`、`ORDER_DETAIL`、`ORDER_CONFIRM`、`REVIEW_CREATE` |
| 商家 | `SHOP_UPDATE`、`PRODUCT_*`、`CATEGORY_*`、`MERCHANT_ORDER_*`、`ORDER_ACCEPT`、`ORDER_REJECT`、`ORDER_PREPARE`、`MERCHANT_STATS` |
| 骑手 | `RIDER_STATUS`、`RIDER_ORDER_LIST`、`ORDER_CLAIM`、`ORDER_PICKUP`、`ORDER_DELIVER`、`RIDER_STATS` |
| 管理员 | `ADMIN_USER_*`、`ADMIN_ORDER_*`、`OPERATION_LOG_*`、`ADMIN_STATS` |
| 地图 | `MAP_LOAD`、`ROUTE_GET` |
| 推送 | `ORDER_NEW`、`ORDER_STATUS_CHANGED`、`ORDER_CANCELLED` |

### 错误码（先定分组）

`OK`；认证类（`AUTH_FAILED`、`ACCOUNT_DISABLED`）；权限类（`FORBIDDEN`）；参数/校验类（`INVALID_REQUEST`、`VALIDATION_FAILED`）；业务类（`INSUFFICIENT_BALANCE`、`INSUFFICIENT_STOCK`、`INVALID_STATE`、`ALREADY_CLAIMED`、`ALREADY_PROCESSED`、`NOT_FOUND`、`DUPLICATE`）；系统类（`DB_ERROR`、`INTERNAL_ERROR`、`ROUTE_UNREACHABLE`）。

## 7. 服务端线程与推送模型

- `ServerSocket` 负责接收连接；每个连接由一个读循环持续读取 JSON 行。
- 读到的请求提交给业务线程池处理，处理结果回写；连接上发送必须加锁，避免多条响应/推送交叉。
- `SessionManager` 维护 `账号 → 会话`，登录成功后绑定账号与角色；未登录连接只能访问认证消息。
- `MessageDispatcher` 按 `type` 分发到处理接口实现（接口 + 实现，满足课程接口知识点）。
- `PushService` 在数据库事务提交后推送：学生收到的状态变更、商家的新订单、骑手的可抢订单变化。
- `ScheduledExecutorService` 扫描超时未支付订单并关闭；关闭服务时释放线程池、连接池和 Socket。
- 客户端：后台线程接收响应与推送，按 `requestId` 对应请求；JavaFX 页面更新统一通过 `Platform.runLater`。

## 8. 事务与幂等约定

| 操作 | 关键约束 |
|---|---|
| 支付 | 扣库存、扣余额、记支付流水、改订单状态在同一事务；库存或余额不足整体回滚 |
| 拒单退款 | 恢复库存、退回余额、记退款流水、改状态；订单+业务类型防重复退款 |
| 抢单 | 仅对“待配送且骑手为空”的订单更新，受影响行数=1 才成功；配送记录与订单更新同事务 |
| 推送 | 先提交数据库事务，再发推送；断线重连后重新查询 |
| 状态操作 | 服务端校验角色、订单归属、当前状态；终态不可再变更 |
| 金额 | Java `BigDecimal` + MySQL `DECIMAL`，禁止浮点 |

## 9. 数据库规划（15 张表，B01 定稿）

| 表 | 关键内容 | 约束/索引要点 |
|---|---|---|
| `users` | 账号、密码哈希、独立盐、角色、状态、虚拟余额 | 用户名唯一；余额非负 |
| `merchants` | 店铺资料、所属账号、取餐节点、营业状态 | `user_id` 唯一；节点外键 |
| `riders` | 骑手资料、所属账号、在线状态 | `user_id` 唯一 |
| `products` | 所属店铺、分类、名称、价格、库存、图片、上下架 | 库存非负；店铺/分类外键 |
| `categories` | 分类名、显示顺序 | 归属是否按商家由 B01 定 |
| `addresses` | 学生地址、联系人、电话、地图节点、是否默认 | 节点外键 |
| `cart_items` | 学生、商品、数量 | `(user_id, product_id)` 唯一；数量 > 0 |
| `orders` | 订单号、学生、商家、骑手、地址快照、金额、状态、时间 | 订单号唯一；按用户/商家/骑手/状态建索引 |
| `order_items` | 商品名称/单价快照、数量、小计 | 关联订单；保留历史 |
| `delivery_records` | 订单、骑手、抢单/取餐/送达时间、配送费 | 每单一条有效记录（`order_id` 唯一） |
| `reviews` | 关联订单、评价对象、评分、内容 | 订单+评价对象防重复 |
| `wallet_transactions` | 账号、订单、业务类型、变动金额、时间 | 订单+业务类型防重复；按账号索引 |
| `map_nodes` | 地点名称、节点编号、画布坐标 | 主键节点编号 |
| `map_edges` | 起点、终点、道路长度（米） | 长度非负；起点/终点外键 |
| `operation_logs` | 操作账号、事件、关联对象、结果、时间 | 按时间/账号建索引 |

脚本后续放在 `sql/`，建议拆为 `01_schema.sql`（建库建表）、`02_seed.sql`（演示数据）、`99_reset.sql`（重置演示数据）。

## 10. 地图与智能配送

- 服务端从 `map_nodes`、`map_edges` 构建邻接表；商家取餐点和学生地址都引用节点编号。
- 算法模块提供：同点返回距离 0；不可达返回明确结果；`PriorityQueue` 实现 Dijkstra；返回节点序列和总距离。
- 订单/配送信息带路径节点序列与距离；客户端用地图组件按画布坐标绘制并高亮路径。
- 测试覆盖：同点、不可达、多条路径、不同起点终点。

## 11. 界面规划（JavaFX + FXML + CSS）

| 角色 | 页面（初步） |
|---|---|
| 公共 | 登录、注册、按角色进入首页 |
| 学生 | 首页、商家列表/搜索、商品分类与排序、购物车、地址管理、下单/支付、我的订单、订单详情、评价、配送进度/地图 |
| 商家 | 首页、店铺资料与营业状态、商品管理（分类/上下架/图片/库存）、订单接单/拒单/出餐、营业额统计 |
| 骑手 | 首页、上下线、可抢订单、当前配送、取餐/送达、路径地图、历史与收入 |
| 管理员 | 用户/商家/骑手/订单查询、账号启停、操作日志、统计图表、CSV 导出 |

客户端布局约定：FXML 描述结构，CSS 统一视觉；公共按钮、表单、弹窗、空状态样式由 C11 统一维护；地图、统计图做成可复用组件。

## 12. 实施顺序（与方案的 44 项任务对应）

| 阶段 | 目标 | 对应任务 |
|---|---|---|
| 0 框架 | 多模块骨架、包结构、设计约定（当前） | A01 |
| 1 公共与数据层 | 实体、枚举、协议、15 张表、连接池、事务、登录权限 | A02/A03、B01–B07 |
| 2 网络与页面骨架 | Socket 服务端、会话、请求分发、客户端登录页与首页 | A04–A07、B08、C01、D01 |
| 3 商品与下单 | 店铺/商品/购物车/地址、下单支付、商家接单出餐 | C02–C08、D02–D06 |
| 4 抢单与地图配送 | 并发抢单、取餐送达、路径规划、地图展示、确认评价 | A08–A10、C09–C10、D07–D11 |
| 5 统计与日志 | 操作日志、CSV、营业额/收入/管理员报表 | B09–B11、C11 |
| 6 打包与答辩 | 断网冷启动、并发与异常场景、打包、八分钟演示彩排 | A11、全员 |

范围控制原则：先保证“一笔订单完整闭环”（阶段 0–4），再加统计/日志/打包等增强项；任何阶段若时间不足，优先保住支付、拒单退款、并发抢单、路径展示这几个评分点。

## 13. 当前状态与待确认

1. **开发周期**：方案为四周，此前沟通提到只剩约 1.5 周；仍需确认是否裁剪统计图表、CSV、jpackage 等 A/B/C 增强项。
2. **MySQL**：建表/演示数据脚本已在临时 MySQL 8.0.46 实例上验证；团队本机 MySQL80 仍需填写 `db.properties` 并执行 `sql/` 脚本。
3. **路径计算位置**：已采用“服务端计算、客户端渲染”，无需再确认。
4. **已实现范围**：D01–D11 完成；管理员端、购物车、评价、CSV/图表、打包等见 [D-tasks.md](D-tasks.md) 的“未包含”。
