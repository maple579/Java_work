# AGENTS.md · 给编码 agent 的协作规则

本仓库是四人 Java 课程设计“校园外卖及智能配送系统”。四名成员各自用 agent 并行开发，**互相之间只通过已经写好的契约代码对接**。开始工作前先读完本文件，再读 `README.md` 了解功能。

开工时先问清楚：**你在为哪位成员（A / B / C / D）工作。** 只做该成员的任务，只改该成员的文件。

## 1. 环境与命令

- JDK 21 及以上（语言级别 21），Maven 3.9 及以上，MySQL 8.0。JavaFX 由 Maven 自动下载，不需要本地 SDK。
- 若 `java -version` 显示旧版本，先设置 `JAVA_HOME` 指向 JDK 21+。

| 用途 | 命令（在仓库根目录执行） |
|---|---|
| 编译并跑全部测试 | `mvn test` |
| 安装各模块（其他命令前先执行一次） | `mvn install -DskipTests` |
| 重置数据库 | `mysql -u root -p --default-character-set=utf8mb4 -e "source sql/schema.sql; source sql/data.sql"` |
| 启动服务端 | `mvn -pl campus-server exec:java` |
| 启动客户端（连服务端） | `mvn -pl campus-client javafx:run` |
| 启动客户端（离线假数据，开发界面用） | `mvn -pl campus-client javafx:run -Dclient.main=com.campus.client.MockClientMain` |

数据库密码通过环境变量 `CAMPUS_DB_PASSWORD` 提供（还有 `CAMPUS_DB_URL`、`CAMPUS_DB_USER`），**不要写进代码或配置文件**。演示账号：`student01`、`merchant01`、`rider01`、`rider02`、`admin01`，密码都是 `123456`。

## 2. 契约文件（冻结，不要修改）

以下文件是四人之间的接口。**agent 不得修改。** 如果确实需要改（例如缺字段、缺消息类型），停下来告诉成员，由成员在群里和全组商量后再改。

| 文件 | 内容 |
|---|---|
| `campus-common/**`（`PathFinders.java` 除外，见 A） | 实体类、订单状态、全部消息类型及请求/响应类型、Json 工具、路径接口 |
| `sql/schema.sql` | 8 张表的结构 |
| `campus-server/.../core/**` | 会话、处理器接口、分发器、业务异常、推送入口 |
| `campus-server/.../db/Db.java`、`OrderReader.java` | 数据库连接与事务、统一的订单读取 |
| `campus-server/.../ServerMain.java` | 注册各成员的模块 |
| `campus-client/.../ClientApp.java`、`ClientMain.java`、`MockClientMain.java`、`Navigator.java`、`AppContext.java` | 启动和页面切换 |
| `campus-client/.../net/Net.java`、`Transport.java`、`MockTransport.java`、`MockData.java` | 客户端调用服务端的唯一入口、假数据机制 |

**最重要的一个文件是 `campus-common/src/main/java/com/campus/common/protocol/MessageType.java`**：它列出了每个消息类型的负责人、请求类型、响应类型和允许的角色。实现或调用任何功能前先查它。

## 3. 文件归属

包路径前缀：服务端 `com.campus.server`，客户端 `com.campus.client`。只能在自己的目录里新建和修改文件。

| 成员 | 服务端 | 客户端 | 其他 |
|---|---|---|---|
| A · 组长 | `net/**`、`map/**` | `net/SocketTransport.java`、`ui/map/**` | `campus-common/.../path/` 下新增 `DijkstraPathFinder.java`，并修改 `PathFinders.java` 中的那一行 |
| B | `auth/**`、`admin/**`、新建 `log/**` | `ui/login/**`、`ui/admin/**` | `sql/data.sql` |
| C | `student/**` | `ui/student/**`、`src/main/resources/css/campus.css` | — |
| D | `merchant/**`、`rider/**` | `ui/merchant/**`、`ui/rider/**` | — |

- 测试代码放在对应模块 `src/test/java` 下与自己相同的包里。
- 需要别人的功能时，**调用契约里已有的接口，不要自己再实现一份**。别人还没做完也不用等，见第 4 节。
- 不要新增 Maven 依赖。确实需要时告诉成员。

## 4. 怎样做到互不等待

| 依赖的东西 | 还没做完时怎么办 |
|---|---|
| 网络（A） | 服务端逻辑用 JUnit 直接调用 `HandlerRegistry.dispatch` 测试，参考 `HandlerRegistryTest`；界面用假数据模式运行 |
| 登录（B） | 服务端测试用 `Session.loggedIn(id, username, role)` 造一个已登录会话；假数据模式下登录已可用 |
| 推送（A） | 业务代码照常在事务提交后调用 `Push.orderUpdated(order)`，A 完成前它什么都不做 |
| 路径算法和地图组件（A） | 照常调用 `PathFinders.create(map)` 和 `new MapView(map)`，现在是临时实现，A 完成后自动变成真的 |
| 别人负责的订单状态（如 D 需要“待接单”的订单） | 测试前自己用 SQL 插入测试数据，不要等别人的功能 |
| 界面要的数据 | 在自己包里的 `XxxMock.java` 中用 `mock.on(类型, 请求 -> 假数据)` 提供 |

## 5. 编码约定

- **服务端处理器**：在自己的 `XxxModule.register` 里 `registry.register(MessageType.X, (Session s, 请求类型 req) -> { ... return 响应; })`。请求和响应类型必须与 `MessageType` 中声明的一致。
- **权限**：登录和角色由分发器统一检查，处理器只需检查归属（例如这个订单是不是当前商家的店铺、是不是当前骑手接的单）。不符合时抛 `BizException(ResultCode.FORBIDDEN, "原因")`。
- **业务失败**：抛 `BizException(对应的 ResultCode, "给用户看的中文原因")`，不要返回 null 或自定义错误格式。
- **数据库**：只用 `PreparedStatement`。多条 SQL 必须一起成功时用 `Db.inTransaction`。返回订单统一用 `OrderReader`。金额用 `BigDecimal`，不用 double。
- **订单状态**：只按 `OrderStatus` 注释里的流转图修改。改状态的 SQL 带上当前状态条件（`WHERE id = ? AND status = ?`），受影响行数为 0 就抛 `INVALID_STATE`，这样重复点击不会重复扣款或退款。
- **推送**：事务提交之后再调用 `Push.orderUpdated(order)`，不要在事务里推。
- **客户端**：调用服务端只用 `Net.call` / `Net.onPush`，回调已在 JavaFX 线程，可以直接改界面。页面入口是各自 `XxxHome.create()`，签名不要改。样式只用 `campus.css` 中的样式类。
- 界面文字、注释、提示信息用中文。代码风格与现有文件一致。

## 6. 各成员任务与完成标准

每项都能**独立完成、独立验收**，不依赖别人的进度。任务编号与 `README.md` 对应。

### A · 组长
1. **A03 SocketServer**：按 `SocketServer.java` 注释实现，线程池处理多客户端，并实现、安装 `Push.Service`。完成标准：JUnit 启动服务端，用两个 Socket 客户端各发一条请求都能收到响应；断开后服务端不报错。
2. **A04 SocketTransport**：按注释实现。完成标准：连上 A03 的服务端，`Net.call(LOGIN, ...)` 能收到响应（B 未完成时收到 `NOT_IMPLEMENTED` 也算通）。
3. **GET_MAP**：在 `MapModule` 中实现。完成标准：JUnit 通过 dispatch 读到 12 个节点和 16 条道路。
4. **A05 DijkstraPathFinder**：实现后修改 `PathFinders.create`。完成标准：JUnit 覆盖同点、不可达（12 号节点）、有多条路线时取最短。
5. **A06 MapView**：画出节点、道路、高亮路径和总距离。完成标准：假数据模式下能显示地图和路径。

### B · 数据库与用户
1. **B03 登录**：`LOGIN`、`LOGOUT`、`MY_PROFILE`。完成标准：JUnit 覆盖正确密码、错误密码、账号不存在、账号已禁用。
2. **B04 登录页**：可重写 `LoginView`，保留 `create()` 和 `Navigator.goHome`。完成标准：假数据模式下五个账号都能进入对应首页，失败显示原因。
3. **B05 管理员端**：`ADMIN_ORDERS` 和 `AdminHome`（订单列表、详情、导出 UTF-8 CSV）。完成标准：JUnit 测处理器；界面用 `AdminMock` 的假数据可查看并导出。
4. **B06 操作日志**：在 `server/log/` 提供写日志文件的工具方法，并在登录中使用。完成标准：登录后日志文件中有记录。其他成员联调阶段再接入。

### C · 学生端
1. **C02、C03 浏览与购物车**：`LIST_SHOPS`、`LIST_PRODUCTS`，界面含搜索、价格排序、购物车。完成标准：JUnit 测处理器；假数据模式下界面可用。
2. **C04 下单支付**：`PLACE_ORDER`，同一事务扣余额、扣库存、写订单和明细。完成标准：JUnit 覆盖成功、余额不足、库存不足，失败时余额和库存不变；两个线程同时买库存为 1 的商品只有一个成功。
3. **C05 订单跟踪**：`MY_ORDERS`、`CONFIRM_RECEIPT`，界面监听 `ORDER_UPDATED` 刷新，并用 `MapView` 显示路径。完成标准：JUnit 测确认收货的状态检查；假数据模式下用 `mock.push` 能看到状态刷新。
4. **C01、C06 首页与公共样式**：`StudentHome`、`campus.css`。

### D · 商家与骑手
1. **D01 商品管理**：`MY_SHOP_PRODUCTS`、`SAVE_PRODUCT`。完成标准：JUnit 覆盖新增、修改、上下架、库存为负被拒绝、不能改别家的商品。
2. **D02、D03 接单出餐与拒单**：`SHOP_ORDERS`、`ACCEPT_ORDER`、`FINISH_COOKING`、`REJECT_ORDER`。完成标准：JUnit（自己插入测试订单）覆盖正常流转、拒单后余额和库存恢复、重复拒单不会二次退款。
3. **D05 并发抢单**：`AVAILABLE_ORDERS`、`CLAIM_ORDER`。完成标准：JUnit 多个线程同时抢同一订单，恰好一个成功，`delivery_records` 只有一条。
4. **D04、D06 骑手配送**：`MY_DELIVERIES`、`CONFIRM_DELIVERED`，界面用 `MapView` 显示取餐点到收货点的路径。完成标准：JUnit 覆盖非接单骑手不能确认送达。
5. 商家端和骑手端界面：假数据模式下可用。

## 7. 联调阶段（所有人完成后）

1. 合并四人的分支，`mvn test` 全部通过。
2. 重置数据库，启动服务端，开五个客户端窗口，按 `README.md` 第 7 节的演示脚本完整跑一单。
3. 按 `README.md` 第 7.3 节的验收表逐项检查。

## 8. Git

- 除非成员明确要求，agent **不执行** `git commit`、`git push`、`git merge`、切换分支等操作，由成员自己做。
- 分支命名：`feature/任务编号-简短英文`，例如 `feature/D05-claim-order`。
- 提交前确认 `mvn test` 通过，且只改了自己负责的文件。
