[← 返回 AircraftWar](../README.md)

# 双人联机与云排行榜

一台电脑运行 Go 和 MySQL，两台设备分别运行 Android 客户端。可以用两台模拟器验证全流程，也可以让真机加入同一局域网。只玩单人和本地榜时可跳过本页。

[启动服务](#启动服务) · [连接设备](#连接设备) · [系统架构](#系统架构) · [对战消息](#对战消息) · [云排行榜](#云排行榜)

## 启动服务

使用 Docker Compose 时，宿主机无需单独安装 Go 和 MySQL。启动 Docker 引擎，在项目根目录打开 Bash，按以下步骤操作。

**1. 设置数据库密码。** 已有 `server/.env` 时保留原配置。首次运行时从 [.env.example](../server/.env.example) 创建文件，填写 `MYSQL_PASSWORD` 和 `MYSQL_ROOT_PASSWORD` 并保存。可以用其他文本编辑器代替 `nano`。

```bash
docker compose version
cd server
[ -f .env ] || cp .env.example .env
nano .env
```

**2. 在 `server/` 目录启动两项服务。** [Compose](../server/compose.yaml) 会构建 Go 镜像，等待 MySQL 8.4 就绪后启动服务端。服务端首次连接时会执行 [建表脚本](../server/internal/rank/schema.sql)。

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

**3. 确认服务可用。** 等到 `mysql` 为 `healthy`、`server` 为运行状态，分别检查 HTTP 服务和数据库读取。

```bash
curl -fsS http://localhost:8080/health
curl -fsS http://localhost:8080/api/v1/leaderboards/easy/entries
```

第一条应返回 `{"status":"ok"}`，第二条返回简单榜的记录。若启动失败，在 `server/` 执行 `docker compose logs --tail 80 server mysql`。

## 连接设备

| 客户端 | 对战地址 | 云榜地址 |
| --- | --- | --- |
| Android Studio 模拟器，Debug 默认配置 | `ws://10.0.2.2:8888/ws` | `http://10.0.2.2:8080` |
| 局域网真机，示例地址 | `ws://192.168.1.10:8888/ws` | `http://192.168.1.10:8080` |

### 两台模拟器

在 Android Studio 的 Device Manager 启动两台不同的虚拟设备，分别运行 `app`。两台模拟器都可通过 `10.0.2.2` 访问宿主机。使用两个不同的用户名，进入 **联机 → 随机匹配**，选择同一难度。双方应出现三秒倒计时，随后右上角显示对手状态。

### 真机与模拟器

模拟器保留默认配置。将手机和电脑连入同一局域网，确认手机可访问电脑的 TCP 端口 `8080` 和 `8888`。在手机浏览器打开 `http://电脑局域网地址:8080/health` 检查 HTTP 连接。

手机开启 USB 调试并授权电脑后，**在项目根目录新开 Bash**，将示例 IP 换成电脑的局域网 IPv4 地址。请确保 `adb` 已加入 PATH。两个地址由 [app/build.gradle](../app/build.gradle) 在构建时写入，更改后要重新安装 APK。

```bash
ip=192.168.1.10
bash ./gradlew :app:assembleDebug \
  "-PmatchServerUrl=ws://${ip}:8888/ws" \
  "-PrankServerUrl=http://${ip}:8080"
adb devices
read -r -p "输入 adb devices 列出的手机序列号：" serial
adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
```

### 发布版

Release 默认未设置联机和云榜地址。构建时通过 Gradle 属性 `matchReleaseServerUrl` 和 `rankReleaseServerUrl` 分别提供 `wss://` 和 `https://` 地址。以上局域网明文地址仅用于 Debug。若要对外提供服务，还需要配置 TLS 入口并转发 WebSocket 与 HTTP 请求。

> 当前版本用于课程演示和可信局域网。客户端上报分数，云榜写入与删除接口没有身份认证。公开部署前应补充身份认证、操作授权和成绩校验。

## 系统架构

两台设备分别运行战斗逻辑。服务端同步比分与存活状态，匹配时将两名玩家放入同一局，结算时比较双方的最终分数。云榜上传独立于对战结算。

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

[启动入口](../server/cmd/server/main.go) 使用 Viper 加载 [服务端配置](../server/configs/config.yaml)，通过 Zap 记录日志。排查网络问题时可对照 [Android 消息定义](../app/src/main/java/edu/hitsz/network/match/MatchMessage.java)、[房间管理](../server/internal/match/lobby.go) 和 [对战结算](../server/internal/match/room.go)。

## 对战消息

`/ws` 接收 JSON 对象。以下示例中的 `matchId` 应替换为本轮 `START` 消息的实际值。分数始终传累计值。

| 阶段 | 客户端发送 | 服务端响应或转发 |
| --- | --- | --- |
| 排队 | `{"type":"JOIN","name":"Pilot","difficulty":"easy"}` | 暂无对手时收到 `WAITING`，配对后双方收到 `START` |
| 得分 | `{"type":"SCORE","matchId":"…","score":120}` | 分数变化时转发给对手，拒绝分数回退 |
| 阵亡 | `{"type":"DEAD","matchId":"…","score":150}` | 先阵亡者的成绩锁定，对手收到 `DEAD` |
| 结算 | 保持连接等待 | 双方收到 `RESULT`，含 `scores` 和 `winnerId`，平局时 `winnerId` 为 `null` |

### 好友房间与再战

1. 房主发送 `CREATE_ROOM`，从 `ROOM_CREATED` 获取六位房间码。好友发送 `JOIN_ROOM`，用字符串 `roomCode` 保留开头的零。房间码从创建起最多有效 10 分钟。
2. 服务器用 `ROOM_UPDATE` 通知成员变化。队员发送 `ROOM_AWAY` 或 `ROOM_BACK` 表示切到后台或返回，暂离时无法开局。队员可用 `LEAVE_ROOM` 离开后重新加入。房主解散或断线时房间关闭，客户端可收到 `ROOM_CLOSED`。
3. 房主发送 `START_ROOM` 后，原码失效。双方收到 `START`，之后沿用上表的流程。对局中途断线，另一方收到 `MATCH_ABORTED`。
4. 结算后沿用原连接。双方都发送携带本局 `matchId` 的 `REMATCH`，服务端才用新的 `matchId` 发送 `START`。任一方取消或断线，对方收到 `CANCEL_REMATCH`。上传成绩、返回大厅或关闭结算弹窗都会结束再战邀请。

## 云排行榜

`difficulty` 取 `easy`、`medium` 或 `hell`。用户名去除首尾空白后须为 1–24 个字符，分数为非负整数。每个难度下同一用户名只有一条记录。

| 方法与路径 | 用途与响应 |
| --- | --- |
| `GET /health` | 检查 HTTP 服务，返回 `{"status":"ok"}` |
| `GET /api/v1/leaderboards/{difficulty}/entries` | 完整榜单，按分数降序、达成时间升序排列 |
| `POST /api/v1/leaderboards/{difficulty}/entries` | 请求体示例 `{"name":"Pilot","score":120}`。新增返回 `201`，已有记录返回 `200` |
| `DELETE /api/v1/leaderboards/{difficulty}/entries/{name}` | 用户名需进行 URL 路径编码。成功返回 `204`，记录不存在返回 `404` |

提交成绩时，响应的 `entry` 返回保存后的最高成绩。`outcome` 为 `created` 表示首次上榜，`improved` 表示刷新纪录，`unchanged` 表示保留原分数。

[查看接口实现](../server/internal/rank/rank.go) · [查看最高分写入逻辑](../server/internal/rank/mysql.go) · [返回项目首页](../README.md)
