# D 组任务实现说明（D01–D11）

- 日期：2026-12-18
- 分支：`feature/D-merchant-rider`
- 依据：《Java 课程设计 · 开发方案与四人分工 V1.0》第 3 节 D 组
- 结论：**D01–D11 已全部实现**；服务端业务逻辑、并发抢单、退款幂等、路径计算、TCP 协议、推送与真实 MySQL 兼容性均已验证。

## 1. 实现范围

本分支在工作区 `D:\Gitkuwj\Java261218` 中从 `Java261217` 的框架基线继续开发。除 D 组任务外，为了能在一台电脑上完成“学生下单支付 → 商家接单出餐 → 双骑手抢单 → 配送 → 学生确认 → 统计”的完整闭环，补齐了最小 A/B/C 支撑；支撑代码可以后续替换为 A/B/C 的真实实现。

### D 组任务对照

| 任务 | 实现位置 | 说明 |
|---|---|---|
| D01 商家首页、店铺资料、营业状态 | `MerchantService`、`MerchantDaoJdbc`、`MerchantController`、`merchant-view.fxml` | “店铺”页签可改店名、营业状态并保存；顶部实时显示当前状态 |
| D02 商品增删改查、分类、上下架、历史明细 | `ProductService`、`ProductDaoJdbc`、`CategoryDaoJdbc`、`ProductEditDialog`、`OrderItemDaoJdbc` | 商品表格与编辑对话框；分类管理对话框；上架/下架；订单明细保存商品名和成交单价快照，商品删除后明细保留（`product_id` 置空） |
| D03 商品图片上传与缺图占位 | `ImageStorage`、`ProductEditDialog` | 文件选择、Base64 上传、服务端保存到本地；仅支持 png/jpg/jpeg/gif 且 ≤2MB；对话框显示“暂无图片”占位，列表显示“有图/缺图” |
| D04 库存查询与调整、禁止负数 | `ProductService.updateStock`、`ProductDaoJdbc.updateStock`、`ProductService.saveProduct` | 客户端调整库存；服务端校验非负；数据库 CHECK；扣减库存使用条件更新 |
| D05 接单、拒单、出餐 | `MerchantOrderService`、`OrderDaoJdbc`、`PaymentService.refund`、`MessageRouter` | 接单/拒单/出餐均带条件更新；拒单调用退款逻辑（恢复库存和余额、记退款流水）；成功后广播订单事件 |
| D06 商家已完成订单数和营业额 | `OrderDaoJdbc.merchantStats`、`MerchantController.loadStats` | 只统计 `COMPLETED`；营业额按商品金额 `goods_amount` 合计，同时展示含配送费的订单总额便于核对 |
| D07 骑手首页、上下线、可抢订单、当前任务 | `DeliveryService`、`RiderController`、`rider-view.fxml` | 在线切换、可抢订单表格、当前配送信息 |
| D08 并发抢单 | `DeliveryService.claimOrder`、`OrderDaoJdbc.markClaimed`、`delivery_records` 唯一约束 | 条件 UPDATE（待配送且无骑手）+ 受影响行数=1 判定；配送记录与订单同事务；唯一约束兜底 |
| D09 配送归属、取餐、送达、推送 | `DeliveryService.pickupOrder/deliverOrder`、`DeliveryRecordDaoJdbc`、`MessageRouter` | 服务端校验订单骑手归属；订单和配送记录同时更新时间；动作完成后广播新状态 |
| D10 最短路径、距离与地图 | `MapService`、`campus-algorithm`（`Dijkstra`）、`CampusMapView`、`RiderController` | 服务端用邻接表 + 优先队列计算取餐节点到收货节点路径；客户端画布绘制节点、道路并高亮路径和距离 |
| D11 配送历史与收入核对 | `DeliveryService.history`、`PaymentService.confirmReceipt`、`RiderController` | 已完成订单列表；配送费合计与学生确认后写入钱包的 `RIDER_INCOME` 合计并列显示，便于核对 |

### 最小支撑（A/B/C 部分）

| 支撑 | 位置 | 后续归属 |
|---|---|---|
| 公共实体、枚举、DTO、错误码、请求/响应/推送协议 | `campus-common` | A02/A03 可替换或扩展 |
| 登录认证、PBKDF2 加盐哈希 | `AuthService`、`PasswordUtil` | B05/B06 |
| 15 张表 DDL、索引、约束与演示数据 | `sql/01_schema.sql`、`sql/02_seed.sql` | B01/B02 |
| HikariCP、`Db` 事务/查询工具、JDBC DAO | `campus-server/db`、`campus-server/dao` | B03/B04 |
| TCP 服务端、线程池、会话、消息路由、推送 | `campus-server/net` | A04/A07 |
| 最小学生端：商品列表、地址选择、单商品下单、支付、取消、确认收货 | `OrderService`、`PaymentService`、`StudentController` | C06–C09 |
| 拒单退款事务逻辑 | `PaymentService.refund` | C07 |
| 地图算法与地图组件 | `campus-algorithm`、`MapService`、`CampusMapView` | A08–A10 已可直接使用 |
| 界面基础 CSS | `campus-client/.../app.css` | 可由 C11 公共样式替换 |

**未包含**：管理员端及用户/商家/骑手管理、注册、购物车、地址增删改、商品搜索/筛选/排序、评价、操作日志查询与 CSV、统计图表、打包与断网启动脚本（A11）。

## 2. 数据库与演示数据

- 数据库名：`campus_delivery`，共 15 张表，字段与约束见 `sql/01_schema.sql`。
- 演示数据 `sql/02_seed.sql` 预置 5 个账号、地图节点/道路、1 个商家、2 名骑手、3 个分类、5 个商品、2 个地址，以及一笔已完成历史订单：
  - `student01` 余额 **79.00**（初始 100.00 扣除历史订单 21.00）；
  - `rider01` 余额 **3.00**、配送历史 1 单；`rider02` 余额 0；
  - 番茄牛腩饭库存 **9**（历史订单卖出 1 份）；
  - 商家初始经营统计：已完成 1 单，商品营业额 18.00，含配送费总额 21.00。
- 金额统一使用 `BigDecimal` / MySQL `DECIMAL`；订单地址保存快照；订单明细保存商品名称与单价快照。
- 连接字符集：MySQL 8.0 Windows 客户端默认 `gbk`，导入前脚本会执行 `SET NAMES utf8mb4`，命令行也建议带 `--default-character-set=utf8mb4`。

## 3. 运行与演示

1. 按 `README.md` 导入两个 SQL 脚本，填写 `campus-server/src/main/resources/db.properties`。
2. 启动 `com.campus.delivery.server.ServerMain`（127.0.0.1:18888）。
3. 启动多个 `com.campus.delivery.client.ClientLauncher` 客户端，分别登录 `student01`、`merchant01`、`rider01`、`rider02`。
4. 用商品“照烧鸡腿饭”×2 走一单（总价 30.00 + 配送费 3.00 = 33.00）：
   - 学生下单并支付后，商家窗口无需刷新即可看到新订单（推送）；
   - 商家接单 → 确认出餐后，订单进入“待配送”，两名骑手的可抢列表自动出现；
   - 两名骑手同时抢单，只有一人成功；
   - 成功者进入“当前配送”，显示取餐点（第一食堂节点 4）到收货点（学生宿舍1号楼节点 1）最短路径 500 米并在地图高亮；
   - 取餐、送达、学生确认收货后，订单完成；
   - 商家统计变为：已完成 2 单、商品营业额 48.00、订单总额 54.00；
   - 学生余额 79.00 − 33.00 = 46.00；抢单成功的骑手收入增加 3.00（`rider01` 原有 3.00，若其抢到则变为 6.00；`rider02` 若抢到则从 0 变 3.00）。

管理员账号 `admin01` 可以登录服务端，但客户端暂不提供管理员界面（由 B 负责）。

## 4. 验证记录

### 自动化测试

在 JDK 26 + IDEA 自带 Maven 3.9.16 下执行 `mvn clean test`：

| 模块 | 测试 | 结果 |
|---|---|---|
| `campus-algorithm` | `DijkstraTest`（同点、最短路、不可达、未知节点、负权边） | 5/5 通过 |
| `campus-server` | `DeliveryFlowTest`（H2 MySQL 模式：登录、支付/退款幂等、余额不足回滚、并发抢单、路径、商品/分类/图片、统计、历史快照） | 7/7 通过 |
| `campus-client` | `FxmlLoadTest`（4 个 FXML 加载、控制器注入、CSS 应用） | 1/1 通过 |

### 真实 MySQL 与 TCP 联调

- 临时启动 MySQL 8.0.46 实例（端口 3307，不接触本机 MySQL80），执行 `sql/01_schema.sql`、`sql/02_seed.sql` 成功；验证中文数据（`学生宿舍1号楼` 的 UTF-8 十六进制）正确。
- 服务端连接临时 MySQL，启动 `127.0.0.1:18888`；用独立 TCP 客户端并发登录学生、商家、两名骑手，完成：
  - 登录与角色资料；
  - 学生下单、支付（订单 33.00，学生余额 79.00 → 46.00）；
  - 商家收到 `PAID` 推送，接单、出餐，学生和骑手收到 `ACCEPTED`/`PREPARED` 推送；
  - 两名骑手同时抢单：恰好一人成功，另一人收到 `ALREADY_CLAIMED`；
  - 成功骑手路径距离 500.00 米；取餐、送达，学生收到 `DELIVERED` 推送；
  - 学生确认收货，订单完成；商家统计为 2 单 / 48.00 / 54.00；骑手历史与钱包入账一致；
  - 测试订单号示例：`CD20261218125043535079`，该次并发抢单成功者为 `rider02`。
- 另用客户端自己的 `ServerConnection` 直连服务端验证了真实登录、请求/响应解析、接收 `PUSH_ORDER_EVENT` 推送和拒单退款动作，全部成功。
- 客户端登录界面、`ClientLauncher` 启动方式分别通过 `javafx:run` 和普通 classpath 启动自检（1.5 秒自动退出）。
- 注：本次未在自动化环境中逐按钮点击完整 JavaFX 页面；页面接线由 `FxmlLoadTest` 验证，业务与协议由上述服务端/TCP 测试验证。

## 5. 已知限制与合并说明

1. 推送目前广播给所有已登录会话，由各客户端按事件刷新界面；不是按用户/角色的精准推送。演示和课程规模下可用，A07 可再细化。
2. 商品图片保存为服务端本地绝对路径，客户端在同一台电脑上直接读取；单机演示可用，跨机器部署需改为通过协议或 HTTP 读取。
3. 骑手同时只允许一个进行中的配送任务（待取餐/配送中/已送达待确认），避免“当前任务”出现多条；如需并单派送可调整 `countActiveByRider` 和 `listActiveByRider`。
4. `campus-server/src/main/resources/db.properties` 中的密码仍留空，合并后在团队电脑上填写；该文件已被 Git 忽略。
5. 本分支的 `campus-common`、服务端网络/DAO、学生端等属于最小支撑，合并时可按 A/B/C 的真实代码替换；替换后请保留 D 组 UI 协议中使用的消息类型与 DTO 字段，或同步更新 `MessageTypes`、`MessageRouter`、`MerchantController`、`RiderController`。
6. 本轮未做 jpackage/离线打包/启动批处理，A11 负责。
