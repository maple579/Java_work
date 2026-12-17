# CampusDelivery 校园外卖及智能配送系统

> 当前阶段：**框架阶段**。已完成多模块 Maven 骨架与框架设计文档，尚未开始业务实现。

Java 课程设计大作业。目标是在一台 Windows 电脑上断开外网，用本机 MySQL、一个 Java 服务端和多个 JavaFX 客户端，通过同一笔订单串起下单、接单出餐、骑手抢单、地图配送、确认收货与管理员对账。

## 本机环境

| 组件 | 版本 / 位置 |
|---|---|
| JDK | 26.0.2.1（`C:\Users\stwpq\.jdks\openjdk-26.0.2.1`，IDEA 中 SDK 名 `openjdk-26`） |
| JavaFX SDK | 27.0.1（`C:\Users\stwpq\.jdks\javafx-sdk-27.0.1`） |
| IntelliJ IDEA | 2026.2.2（自带 Maven 3.9.16） |
| MySQL | 8.0，Windows 服务 `MySQL80`，端口 3306（登录与建库待验证） |
| Git | 2.56.0 |

## 多模块结构

| 模块 | 职责 | 直接依赖 |
|---|---|---|
| `campus-common` | 公共实体、DTO、枚举、错误码、通信协议、JSON 工具 | Gson |
| `campus-server` | TCP 服务端、会话、业务逻辑、DAO、调度任务 | campus-common、campus-algorithm、MySQL、HikariCP、SLF4J |
| `campus-client` | JavaFX 客户端（四种角色共用一个程序） | campus-common、JavaFX |
| `campus-algorithm` | 邻接表图、Dijkstra 最短路径（纯 JDK） | 无 |

依赖方向：`campus-client → campus-common`，`campus-server → campus-common + campus-algorithm`。客户端只通过 TCP/JSON 访问服务端，不直接连 MySQL。

## 目录约定

```
Java261217/
├─ pom.xml                 # 父 POM，锁定依赖与插件版本
├─ campus-common/          # 公共层
├─ campus-server/          # 服务端
├─ campus-client/          # JavaFX 客户端
├─ campus-algorithm/       # 地图算法
├─ sql/                    # 建库、表结构、演示数据（待补）
├─ docs/                   # 协议、字典、测试记录、报告素材
│  └─ framework.md         # 当前框架设计
└─ scripts/                # 环境检测、启动、打包脚本（待补）
```

各模块内的分层包结构见 [docs/framework.md](docs/framework.md)。

## 框架设计文档

- [docs/framework.md](docs/framework.md)：模块边界、包结构、核心对象、状态机、协议草案、线程模型、事务约定、数据库表规划、地图设计、界面规划与实施顺序。
- 该文档是**设计与约定**，不代表功能已实现；字段、协议和类细节在 A02/A03 阶段定稿。

## 构建方式

**在 IDEA 中**：打开本目录的 `pom.xml`，项目 SDK 选 JDK 26，等待 Maven 同步后，在 Maven 工具窗口执行 `clean package`。

**命令行（PowerShell）**：

```powershell
$env:JAVA_HOME = 'C:\Users\stwpq\.jdks\openjdk-26.0.2.1'
& 'D:\Idea文件夹\IntelliJ IDEA 2026.2.2\plugins\maven-plugin\lib\maven3\bin\mvn.cmd' clean package
```

> 本机 PATH 中默认是 JDK 17，命令行构建时需先设置 `JAVA_HOME` 为 JDK 26；IDEA 中按项目 SDK 运行即可。
> 客户端后续接入 JavaFX 时，会在 `campus-client` 中配置入口类与 `javafx-maven-plugin`。

## 下一步

1. 定稿 A02/A03：公共实体、枚举、错误码、请求/响应/推送协议（先写接口骨架，不接数据库）。
2. B01/B02：15 张表的 DDL、约束、索引和演示数据。
3. 实现顺序与验收对照见 `docs/framework.md` 末尾。
