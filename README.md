# AircraftWar

**Android AircraftWar**，由 软件构造实验的 AircraftWar Java 项目迁移而来。

`Android 11+` · `Java` · `SurfaceView` · `Go` · `WebSocket` · `MySQL 8.4` · `Docker Compose`

| 首页 | 难度选择 | 地狱模式 | 联机大厅 |
| :---: | :---: | :---: | :---: |
| ![首页的开始游戏和排行榜入口](docs/screenshots/home.png) | ![简单、普通和地狱三种难度](docs/screenshots/difficulty.png) | ![地狱模式中的敌机、道具和无敌充能条](docs/screenshots/battle.png) | ![随机匹配、创建房间和加入房间](docs/screenshots/lobby.png) |

[快速试玩](#快速试玩) · [双人联机](#双人联机) · [系统架构](#系统架构) · [服务接口](#服务接口) · [备份与恢复](#备份与恢复) · [常见问题](#常见问题)

## 快速试玩

**单人游戏和本地排行榜可以离线使用。** 首次构建需要联网下载尚未缓存的依赖。

### 1. 获取代码

克隆项目。

```bash
git clone https://github.com/nagi-hikaru/aircraft-war-android.git
cd aircraft-war-android
```

### 2. 运行 Android 客户端

1. 等待 Gradle 同步完成，选择 `app` 和目标设备，点击 **Run**。
2. 首次启动时点击首页左上角的 **设置 → 用户名**，输入并保存非空用户名。应用会在本机记住它。
3. 点击 **开始游戏**，按钮展开后选择 **单人**，再选择难度。三秒倒计时结束后自动开火。

### 3. 操作与玩法

- **移动**　按住画面拖动，战机跟随手指的相对位移。抬手换位置再按下，战机不会瞬移。
- **难度**　简单模式不生成 Boss。普通和地狱模式的 Boss 出现间隔分别为 1,200 分和 1,500 分，同一时间最多出现一架。地狱模式的 Boss 会逐次增加生命值。
- **防护**　受击后战机会短暂闪烁，期间免伤。击杀不同敌机获得不同充能，充满后自动开启约 4 秒护盾，底部进度条倒退，护盾期间不再充能。
- **控制**　单人模式可暂停、继续或退出。联机对战不提供暂停。右上角喇叭可快速静音，首页 **设置 → 声音** 可分别调整总音量、背景音量和特效音量。

| 道具 | 效果 |
| --- | --- |
| 治疗 | 恢复 30 点生命值，最多恢复到 150 点 |
| 散射 | 切换为扇形弹道，持续 8 秒 |
| 环射 | 向四周发射子弹，持续 5 秒 |
| 炸弹 | 清除敌方子弹，对 Boss 以外的敌机造成伤害或直接摧毁 |
| 冰冻 | 让敌方子弹和多数敌机停止移动，精英 Pro 敌机减速，Boss 不受影响。屏幕两侧会出现霜冻效果 |

参数见 [通用配置](app/src/main/assets/config/general.properties) 和 [各难度配置](app/src/main/assets/config/)。

## 双人联机

联机对战和云排行榜共用一个 Go 服务进程。**两台设备只需连接同一套服务**。使用 Docker Compose 启动时，宿主机无需另装 Go 或 MySQL。

### 启动服务端

启动 Docker Desktop，在项目根目录运行以下命令。首次运行会从模板创建 `server/.env`，已有文件会保留。

```bash
docker compose version
cd server
[ -f .env ] || cp .env.example .env
nano .env
```

为 `MYSQL_PASSWORD` 和 `MYSQL_ROOT_PASSWORD` 分别设置非空密码并保存。继续在 `server/` 中运行。

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

等待 `mysql` 显示 `healthy`、`server` 处于运行状态。健康检查应返回 `status = ok`。

### 连接设备

| 使用场景 | 对战地址 | 云排行榜地址 |
| --- | --- | --- |
| Android Studio 模拟器，调试版默认值 | `ws://10.0.2.2:8888/ws` | `http://10.0.2.2:8080` |
| 局域网真机，以下为示例 | `ws://192.168.1.10:8888/ws` | `http://192.168.1.10:8080` |

**两个模拟器**可直接运行默认调试版。**真机和模拟器混合调试**时，模拟器保留默认配置，手机与电脑连接同一局域网，确保手机可访问电脑的 TCP 端口 `8888` 和 `8080`。

将下面的示例 IP 替换为电脑的局域网 IPv4 地址。服务器地址会在构建时写入客户端，修改后需要重新构建并安装。

```bash
ip=192.168.1.10
bash ./gradlew :app:assembleDebug "-PmatchServerUrl=ws://${ip}:8888/ws" "-PrankServerUrl=http://${ip}:8080"
adb devices
read -r -p "输入 adb devices 列出的手机序列号：" serial
adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
```

### 完成一场对战

两台设备分别设置用户名，点击 **开始游戏 → 联机**。建议使用不同的名字，方便区分成绩。

| 入口 | 如何开局 | 结算后 |
| --- | --- | --- |
| 随机匹配 | 双方点击「随机匹配」并选择相同难度，配对成功后开始倒计时 | 可重新匹配或返回大厅 |
| 房间对战 | 房主创建房间并选择难度，发送六位房间码。好友加入后，房主点击「开始对战」 | 双方均点击「再来一局」可沿用难度与对手 |

房间码开局前最多有效 10 分钟。队员离开后可以重新加入，房主解散、房主断线或正式开局后房间码失效。等待时可以短暂切到后台分享房间码，队员暂离期间无法开局。若系统挂起应用导致连接超时，需要重新连接。

对战时右上角显示对手分数和存活状态。先阵亡的一方等待对手结束，双方均阵亡后按最终分数判定胜负，同分为平局。好友对战中，任一方返回大厅、选择上传成绩、关闭结算弹窗或断线都会取消再战。

### 保存与查看成绩

单人结算可选保存到本地或上传到云端。正常完成的联机对战也可手动上传成绩。首页点击 **排行榜 → 本地 / 云端**，进入后切换简单、普通或地狱，长按成绩可发起删除确认。

本地榜使用设备上的 SQLite，云榜使用服务端 MySQL，两个榜单独立保存。每个难度下，同一用户名仅保留最高分。分数相同时，先取得该分数的记录排在前面。

## 系统架构

每台设备独立计算战机移动、射击和碰撞。双方通过 WebSocket 交换比分与存活状态，服务端负责配对和判定胜负。云榜使用单独的 HTTP 接口，只有玩家选择上传时才写入数据库。

```mermaid
flowchart LR
    subgraph S[Go 服务端]
        M["匹配与结算 · 8888/ws"]
        R["云排行榜 · 8080"]
    end
    A[Android 玩家 A] <-->|WebSocket| M
    B[Android 玩家 B] <-->|WebSocket| M
    A -->|HTTP| R
    B -->|HTTP| R
    R -->|GORM| DB[(MySQL)]
    A --> LA[(本地 SQLite A)]
    B --> LB[(本地 SQLite B)]
```

| 模块 | 实现与代码入口 |
| --- | --- |
| 页面与导航 | [MainActivity](app/src/main/java/edu/hitsz/activity/MainActivity.java) 在同一背景上切换菜单内容，[GameActivity](app/src/main/java/edu/hitsz/activity/GameActivity.java) 管理倒计时、暂停和结算。[布局文件](app/src/main/res/layout/) |
| 游戏循环 | [BaseGame](app/src/main/java/edu/hitsz/game/BaseGame.java) 用独立线程更新逻辑和绘制画面。逻辑步长 40 ms，绘制目标 60 FPS，渲染线程读取最近一次的状态快照 |
| 战斗与道具 | [AircraftGame](app/src/main/java/edu/hitsz/game/AircraftGame.java) 处理拖动、生成、碰撞与计分。[战机和射击策略](app/src/main/java/edu/hitsz/aircraft/)、[子弹](app/src/main/java/edu/hitsz/bullet/)、[道具](app/src/main/java/edu/hitsz/prop/) 与 [工厂](app/src/main/java/edu/hitsz/factory/) 各自独立 |
| 画面与音频 | [Image](app/src/main/java/edu/hitsz/Image/) 管理贴图、血条和特效。[AudioManager](app/src/main/java/edu/hitsz/music/AudioManager.java) 使用 HandlerThread 调度 MediaPlayer 背景音乐和 SoundPool 短音效 |
| 数据与网络 | [rank](app/src/main/java/edu/hitsz/rank/) 用 DAO 和 Adapter 分离存储和列表展示。[network](app/src/main/java/edu/hitsz/network/) 复用 OkHttp，分别处理对战和云榜 |
| 服务端 | [启动入口](server/cmd/server/main.go) 加载 [Viper 配置](server/configs/config.yaml) 并使用 Zap 记录日志。[match](server/internal/match/) 使用 Gorilla WebSocket，[rank](server/internal/rank/) 使用 Gin、GORM 和 [MySQL 表结构](server/internal/rank/schema.sql) |

## 服务接口

### 对战消息

连接 `/ws` 后，每条消息是一个 JSON 对象。下表展示随机匹配时一名玩家的消息顺序，`matchId` 使用服务器在 `START` 中分配的实际值。

| 阶段 | 客户端发送 | 服务端响应或转发 |
| --- | --- | --- |
| 排队 | `{"type":"JOIN","name":"Pilot","difficulty":"easy"}` | 等待时收到 `WAITING`，配对后双方收到 `START` |
| 得分 | `{"type":"SCORE","matchId":"…","score":120}` | 对手收到累计分数。服务端拒绝分数回退 |
| 阵亡 | `{"type":"DEAD","matchId":"…","score":150}` | 先阵亡者的成绩锁定，对手收到 `DEAD` |
| 结算 | 保持连接等待 | 双方收到 `RESULT`，含 `scores` 和 `winnerId`，平局时 `winnerId` 为 `null` |

好友对战使用 `CREATE_ROOM` 建房，`JOIN_ROOM` 携带字符串 `roomCode` 加入，保留开头的零。服务端用 `ROOM_CREATED`、`ROOM_UPDATE` 和 `ROOM_CLOSED` 通知变化。队员可发送 `LEAVE_ROOM` 退出，切到后台和返回时分别发送 `ROOM_AWAY` 和 `ROOM_BACK`。房主发送 `START_ROOM` 后沿用上表的对战流程。

好友再战复用原连接。双方发送带本局 `matchId` 的 `REMATCH` 后，服务端用新的 `matchId` 发送 `START`。任一方取消时，对方收到 `CANCEL_REMATCH`。对局中途掉线则由服务端通知另一方 `MATCH_ABORTED`。

### 云排行榜

`difficulty` 取 `easy`、`medium` 或 `hell`。用户名去除首尾空白后须为 1–24 个字符，分数为非负整数。

| 方法与路径 | 用途与响应 |
| --- | --- |
| `GET /health` | 检查 HTTP 服务，返回 `{"status":"ok"}` |
| `GET /api/v1/leaderboards/{difficulty}/entries` | 返回该难度的完整榜单，按分数降序排列 |
| `POST /api/v1/leaderboards/{difficulty}/entries` | 请求体示例 `{"name":"Pilot","score":120}`。新增返回 `201`，已有记录返回 `200` |
| `DELETE /api/v1/leaderboards/{difficulty}/entries/{name}` | 按难度和用户名删除。用户名需进行 URL 路径编码，成功返回 `204`，记录不存在返回 `404` |

提交成绩的响应包含 `outcome` 和 `entry`。`created` 表示首次上榜，`improved` 表示刷新纪录，`unchanged` 表示保留原分数。`entry` 始终返回当前最高成绩。

## 开源协议

本项目的原创代码和文档采用 [MIT 许可证](LICENSE)。课程提供的基础代码、第三方依赖及第三方素材遵循各自的授权条款。
