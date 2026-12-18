# CampusDelivery 校园外卖及智能配送系统

> 当前分支：`feature/D-merchant-rider`
>
> 当前阶段：**D 组任务（D01–D11）已实现**，并补齐了可独立运行和演示所需的最小 A/B/C 支撑。
> 详细的任务对照、验证记录与已知限制见 [docs/D-tasks.md](docs/D-tasks.md)。

Java 课程设计大作业。目标是在一台 Windows 电脑上断开外网，用本机 MySQL、一个 Java 服务端和多个 JavaFX 客户端，通过同一笔订单串起下单、接单出餐、骑手抢单、地图配送、确认收货与管理员对账。

## 本轮实现范围

**D 组任务（已完成）**

- D01 商家首页、店铺资料与营业状态
- D02 商品增删改查、分类管理、上下架，订单明细快照保留
- D03 商品图片选择、上传、本地存储与缺图占位
- D04 库存查询与调整，禁止负库存
- D05 商家接单、拒单退款、出餐
- D06 商家已完成订单数、商品营业额与订单总额统计
- D07 骑手首页、上下线、可抢订单、当前配送任务
- D08 并发抢单（同一订单仅一名骑手成功）
- D09 配送归属校验、取餐、送达及状态推送
- D10 取餐点到收货点的最短路径、距离与地图高亮
- D11 配送历史、配送费合计与钱包入账核对

**为跑通 D 补齐的最小支撑（后续可由 A/B/C 的真实实现替换）**

- 公共实体、枚举、DTO、错误码、请求/响应/推送协议
- 15 张表的建库脚本与演示数据
- 登录认证、PBKDF2 密码哈希、用户/商家/骑手资料
- HikariCP + JDBC DAO + 事务工具
- TCP Socket 服务端、线程池、会话、请求路由、订单推送
- 最小学生端：商品列表、地址选择、单商品下单、支付、取消待支付、确认收货、订单列表
- Dijkstra 最短路径与可复用的校园地图组件

**尚未包含**

- 管理员端界面与用户/商家/骑手管理（B）
- 注册、购物车、地址增删改、商品搜索/筛选排序、评价（B/C）
- 操作日志查询、CSV 导出、统计图表（B）
- 打包与断网启动脚本（A11）

## 本机环境

| 组件 | 版本 / 位置 |
|---|---|
| JDK | 26.0.2.1（`C:\Users\stwpq\.jdks\openjdk-26.0.2.1`，IDEA 中 SDK 名 `openjdk-26`） |
| JavaFX SDK | 27.0.1（`C:\Users\stwpq\.jdks\javafx-sdk-27.0.1`） |
| IntelliJ IDEA | 2026.2.2（自带 Maven 3.9.16） |
| MySQL | 8.0，Windows 服务 `MySQL80`，端口 3306 |
| Git | 2.56.0 |

## 多模块结构

| 模块 | 职责 | 直接依赖 |
|---|---|---|
| `campus-common` | 公共实体、DTO、枚举、错误码、通信协议、JSON/密码工具 | Gson |
| `campus-server` | TCP 服务端、会话、业务服务、DAO、数据库工具 | campus-common、campus-algorithm、MySQL、HikariCP、SLF4J |
| `campus-client` | JavaFX 客户端：登录、商家端、骑手端、最小学生端、地图组件 | campus-common、JavaFX |
| `campus-algorithm` | 邻接表图、Dijkstra 最短路径（纯 JDK） | 无 |

依赖方向：`campus-client → campus-common`，`campus-server → campus-common + campus-algorithm`。客户端只通过 TCP/JSON 访问服务端，不直接连接 MySQL。

## 快速开始

### 1. 初始化数据库

在 MySQL 8.0 中按顺序执行：

```powershell
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
Get-Content .\sql\01_schema.sql -Raw | & $mysql -uroot -p --default-character-set=utf8mb4
Get-Content .\sql\02_seed.sql -Raw | & $mysql -uroot -p --default-character-set=utf8mb4
```

> 脚本内也已加入 `SET NAMES utf8mb4`。Windows 下 MySQL 客户端默认字符集可能是 GBK，建议命令行连接时始终带 `--default-character-set=utf8mb4`，否则中文演示数据可能报“Data too long”。
> `01_schema.sql` 会删除并重建 `campus_delivery` 的 15 张表，请勿对正式数据执行。

### 2. 配置数据库连接

编辑 `campus-server/src/main/resources/db.properties`，填写本机 MySQL 用户名和密码。该文件已被 `.gitignore` 忽略；也可用环境变量 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 覆盖。

数据库连接、15 张表、演示数据和中文导入已在真实 MySQL 8.0.46 上验证通过；验证使用的是临时实例，本机日常 `MySQL80` 仍需自行执行上面的脚本并填写密码。

### 3. 启动服务端

在 IDEA 中打开项目根 `pom.xml`，项目 SDK 选 JDK 26，等待 Maven 同步，运行：

```text
com.campus.delivery.server.ServerMain
```

启动成功后会监听 `127.0.0.1:18888`。数据库不可用时会打印明确错误并退出。

### 4. 启动客户端

在 IDEA 中运行：

```text
com.campus.delivery.client.ClientLauncher
```

也可以在多个终端用 Maven 启动多个客户端窗口（先安装模块）：

```powershell
$env:JAVA_HOME = 'C:\Users\stwpq\.jdks\openjdk-26.0.2.1'
& 'D:\Idea文件夹\IntelliJ IDEA 2026.2.2\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' install -DskipTests
& 'D:\Idea文件夹\IntelliJ IDEA 2026.2.2\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' -f campus-client/pom.xml javafx:run
```

> IDEA 中需要同时打开学生、商家、骑手等多个窗口时，可在客户端 Run Configuration 中允许运行多个实例（Allow multiple instances），或直接用上面的 Maven 命令启动多个进程。每个窗口是独立 TCP 会话。

### 5. 演示账号

密码均为 `123456`：

| 账号 | 角色 | 说明 |
|---|---|---|
| `student01` | 学生 | 初始余额 79.00（含一笔已完成历史订单） |
| `merchant01` | 商家 | 店铺“第一食堂·明厨小馆” |
| `rider01` | 骑手 | 初始余额 3.00，历史已完成 1 单 |
| `rider02` | 骑手 | 无历史订单 |
| `admin01` | 管理员 | 本演示包未提供管理员界面 |

### 6. 建议演示顺序

1. 学生登录，选择商品“照烧鸡腿饭”×2、地址“学生宿舍1号楼 301”，点击“下单并支付”。
2. 商家窗口自动出现新订单，依次“接单”“确认出餐”。
3. 两名骑手先点击“已下线”切到在线；商家出餐后，两人的“可抢订单”都会出现该订单。
4. 两名骑手几乎同时点“抢单”：一名成功，另一名收到“订单已被其他骑手抢走”。
5. 成功抢单的骑手在“当前配送”看到取餐点到收货点的最短路径（500 米）和地图高亮，依次“确认取餐”“确认送达”。
6. 学生端“确认收货”，订单变为已完成。
7. 商家“经营统计”和骑手“配送历史”核对订单数、营业额、配送费与钱包入账。

## 构建与测试

```powershell
$env:JAVA_HOME = 'C:\Users\stwpq\.jdks\openjdk-26.0.2.1'
& 'D:\Idea文件夹\IntelliJ IDEA 2026.2.2\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' clean test
```

当前自动化测试：算法 5 项、服务端 H2 集成测试 7 项、客户端 FXML 加载测试 1 项，全部通过。另外已用真实 MySQL 8.0.46 + TCP 服务端做过完整订单流程与双骑手并发抢单验证，详见 [docs/D-tasks.md](docs/D-tasks.md)。

## 已知限制

- 服务端推送采用广播给所有已登录会话，客户端按事件自行刷新；单机小规模演示够用，尚未做按用户/角色的精确投递。
- 商品图片保存为服务端本地绝对路径，适合单机演示；换机器或多人独立部署时需要改为协议传输或 HTTP 资源服务。
- 骑手同时只允许一个进行中的配送任务（含已送达待确认）；学生确认后才可接下一单。
- 管理员端、购物车、地址/分类完整管理界面、评价、操作日志审计、CSV/图表与离线打包尚未实现，见“尚未包含”。

## 文档

- [docs/D-tasks.md](docs/D-tasks.md)：D01–D11 任务对照、实现文件、验证记录、演示步骤与合并说明。
- [docs/framework.md](docs/framework.md)：总体架构、模块边界、协议、状态机、数据库规划与实施顺序。
