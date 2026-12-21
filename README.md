# AircraftWar2026 · 飞机大战

基于 Java 的 Android 飞行射击游戏，支持单人闯关、双人联机对战和云排行榜。Android 端使用 `SurfaceView` 绘制游戏，Go 服务端负责联机匹配与云端成绩，使用 MySQL 持久化云榜。

- **单人游戏**支持简单、普通、地狱三种难度。拖动英雄机躲避敌机和子弹，击杀敌机可积攒无敌充能。
- **联机对战**支持同难度随机匹配和六位房间码好友对战。双方各自操作英雄机，游戏中可查看对手分数和存活状态，服务端在双方阵亡后根据最终分数判定胜负。
- **排行榜**分为本地与云端，每个难度独立排名。同一榜单中，同一用户名只保留最高分。本地成绩保存在手机的 SQLite 数据库，上传后的云端成绩可跨设备查询。

## 快速启动

### 1. 准备环境

- Android Studio。Gradle 使用 JDK 21，项目内置 Gradle Wrapper（9.5.0），Android Gradle 插件为 9.3.3。
- Android SDK Platform 36.1 和 Android SDK Platform-Tools。模拟器或真机需要 Android 11（API 30）及以上。
- 本地运行联机和云榜时，打开 Docker Desktop，并确认 `docker compose version` 可执行。Compose 会构建 Go 服务并运行 MySQL 8.4。

### 2. 启动 Go 和 MySQL

在项目根目录打开 PowerShell，进入 `server`，从模板创建本机配置。

```powershell
Set-Location server
if (-not (Test-Path .env)) {
    Copy-Item .env.example .env
}
notepad .env
```

首次配置时，填写 `MYSQL_PASSWORD` 和 `MYSQL_ROOT_PASSWORD`。保存后运行以下命令。

```powershell
docker compose up -d --build
docker compose ps
```

等 `mysql` 变为 `healthy`，`server` 显示 `Up`。 以后从 `server` 目录执行 `docker compose up -d` 即可启动已有镜像。成绩保存在 Compose 的 `mysql_data` 命名卷中。

### 3. 运行 Android 客户端

1. 在 Android Studio 打开包含 `settings.gradle` 的项目根目录，等待 Gradle 同步。
2. 在 **Device Manager** 启动模拟器，选中 `app` 运行配置，点击 **Run**。
3. 在游戏首页点左上角的设置按钮，保存用户名。应用会记住该用户名。
4. 点击 **开始游戏 → 单人**，选择难度。结算时可以选择 **保存到本地排行榜** 或 **上传到云排行榜**。
5. 两台设备连接同一台 Go 服务，分别设置用户名，点击 **开始游戏 → 联机** 进入大厅。
   - **随机匹配**　双方选择相同难度，配对成功后自动开始。
   - **好友对战**　房主点击「创建房间」并选择难度，复制六位房间码发给好友。好友点击「加入房间」，输入或粘贴房间码。房主确认队员后点击「开始对战」，双方按房主的难度进入三秒倒计时。结算时，双方都点击「再来一局」即可与原对手按同一难度再战，无需重新输入房间码。任一方返回大厅、上传成绩、关闭结算弹窗或断线都会取消再战。
6. 点击首页的 **排行榜** 并选择 **本地** 或 **云端**。进入榜单后可切换难度，长按成绩可以打开删除确认窗口。

房间码在开局前最多有效 10 分钟。队员退出后可以重新加入，房主解散、断线或正式开局后房间码失效。等待时可短暂切到后台分享房间码，队员暂离期间无法开局。系统挂起应用导致连接超时后需要重新连接。

单人开局和本地榜单可以离线使用。Android 模拟器的调试版默认使用以下地址。

| 服务 | 模拟器地址 |
| --- | --- |
| 联机匹配 | `ws://10.0.2.2:8888/ws` |
| 云排行榜 | `http://10.0.2.2:8080` |

### 真机调试

让手机和运行 Docker 的电脑连接同一个局域网，并允许手机访问电脑的 `8080` 和 `8888` 端口。把示例中的 `192.168.1.10` 换成电脑的局域网 IPv4 地址。

在项目根目录用以下命令构建调试 APK，再安装到已连接的手机。

```powershell
.\gradlew.bat :app:assembleDebug "-PmatchServerUrl=ws://192.168.1.10:8888/ws" "-PrankServerUrl=http://192.168.1.10:8080"
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

发布版使用 `matchReleaseServerUrl` 和 `rankReleaseServerUrl`，分别填写 `wss://` 和 `https://` 地址。

## 服务接口

联机使用 `/ws` 的 WebSocket 连接，每条消息是一个 JSON 对象。随机匹配使用 `JOIN` 提交用户名和难度。好友房间使用 `CREATE_ROOM` 建房、`JOIN_ROOM` 按 `roomCode` 加入、`LEAVE_ROOM` 退出。服务端通过 `ROOM_CREATED`、`ROOM_UPDATE` 和 `ROOM_CLOSED` 通知房间状态。队员切换前后台时发送 `ROOM_AWAY` 或 `ROOM_BACK`。房主发送 `START_ROOM` 后，两种模式共用 `START` 开局消息，使用 `SCORE` 与 `DEAD` 上报累计分数和最终分数。服务端发送匹配状态、对手状态及最终 `RESULT`。

好友对战结算后沿用原连接。客户端发送携带本局 `matchId` 的 `REMATCH` 或 `CANCEL_REMATCH`。双方都同意后，服务端用新的 `matchId` 发送 `START`。任一方取消或断线时，服务端向对方发送 `CANCEL_REMATCH` 并释放房间。

云榜接口使用 HTTP。`difficulty` 取 `easy`（简单）、`medium`（普通）或 `hell`（地狱）。

| 方法与路径 | 用途 |
| --- | --- |
| `GET /health` | 检查 Go HTTP 服务 |
| `GET /api/v1/leaderboards/{difficulty}/entries` | 获取该难度的完整榜单，按分数降序排列 |
| `POST /api/v1/leaderboards/{difficulty}/entries` | 提交成绩，请求体示例 `{"name":"Pilot","score":120}` |
| `DELETE /api/v1/leaderboards/{difficulty}/entries/{name}` | 删除指定难度的成绩，用户名用 URL 路径编码 |

提交成绩返回 `created`、`improved` 或 `unchanged`，同时返回当前最高成绩。新记录返回 `201`，已有记录返回 `200`。删除成功返回 `204`。

## 项目结构

| 目录 | 职责 |
| --- | --- |
| `app/src/main/java/edu/hitsz/activity/` | 首页、难度选择、游戏页、排行榜与弹窗 |
| `app/src/main/java/edu/hitsz/game/` | 游戏循环、触摸处理、绘制、碰撞和难度配置 |
| `app/src/main/java/edu/hitsz/network/` | 复用 OkHttp，处理联机消息和云榜请求 |
| `app/src/main/java/edu/hitsz/rank/` | 排行榜数据与 SQLite 存储 |
| `app/src/main/res/` | 布局、图片、音效与文字资源 |
| `server/cmd/server/` | Go 服务启动入口 |
| `server/internal/match/` | WebSocket 消息、匹配队列和对战房间 |
| `server/internal/rank/` | 云榜 REST 接口、GORM 数据访问与建表 SQL |
| `server/configs/` | Viper 加载的服务端配置 |
| `server/compose.yaml` | Go、MySQL 和数据卷的编排配置 |

## 构建检查

在项目根目录构建 Android 调试版并运行单元测试任务。

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

安装 Go 1.25 或更高版本后，可从项目根目录进入 `server` 单独检查后端构建。

```powershell
Set-Location server
go build ./...
```

## 开源协议

本项目的原创代码和文档采用 [MIT 许可证](LICENSE)。课程提供的基础代码、第三方依赖及第三方素材遵循各自的授权条款。
