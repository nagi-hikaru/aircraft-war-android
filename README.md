<h1 align="center">
  <img src="docs/aircraft-war.svg" alt="AircraftWar · 飞机大战" width="100%">
</h1>

<p align="center">
  Android 11+ · 离线单人 · 双人联机
</p>

<p align="center">
  <a href="https://github.com/nagi-hikaru/aircraft-war-android/releases/download/v1.0.0/AircraftWar-v1.0.0.apk"><strong>⬇ 下载 APK（v1.0.0 离线版）</strong></a> · <a href="https://github.com/nagi-hikaru/aircraft-war-android/releases/tag/v1.0.0">版本说明</a>
</p>

<p align="center">
  <a href="#快速开始">开始游戏</a> · <a href="#飞行手册">玩法</a> · <a href="#双人对战">联机</a> · <a href="docs/multiplayer.md">部署</a> · <a href="#开发指南">开发</a>
</p>

<p align="center">
  <a href="docs/screenshots/home.png"><img src="docs/screenshots/home.png" width="23%" alt="首页，开始游戏和排行榜"></a>
  <a href="docs/screenshots/difficulty.png"><img src="docs/screenshots/difficulty.png" width="23%" alt="难度选择，简单、普通和地狱"></a>
  <a href="docs/screenshots/battle.png"><img src="docs/screenshots/battle.png" width="23%" alt="地狱模式实战，躲避敌机并拾取补给"></a>
  <a href="docs/screenshots/lobby.png"><img src="docs/screenshots/lobby.png" width="23%" alt="联机大厅，随机匹配、创建房间和加入房间"></a>
</p>

## 快速开始

AircraftWar 由软件构造实验中的 Windows 单机 Java 游戏迁移而来。**单人模式和本地排行榜可离线使用**。准备一部运行 Android 11 或更高版本的手机，也可以直接使用 Android Studio 模拟器。

### 直接安装

点击上方 **下载 APK**，在手机上打开 `AircraftWar-v1.0.0.apk` 完成安装。首次启动时，在 **设置 → 用户名** 保存名字，再点 **开始游戏 → 单人** 选择难度。

离线版未配置联机和云榜地址。要使用这两项功能，请按照 [联机部署指南](docs/multiplayer.md) 启动服务并从源码构建客户端。

### 从源码运行

```bash
git clone https://github.com/nagi-hikaru/aircraft-war-android.git
cd aircraft-war-android
```

1. 用 Android Studio 打开项目根目录。Gradle 使用 **JDK 21**，在 SDK Manager 安装 **Android SDK Platform 36.1** 和 **Platform-Tools**。
2. 等待 Gradle 同步完成，选择 `app` 和目标设备，点击 **Run**。首次构建需要联网下载依赖。
3. 在首页左上角的 **设置 → 用户名** 保存名字。点 **开始游戏**，按钮会从中间分开。选左侧的 **单人 → 简单**，三秒后起飞。

## 飞行手册

战机会自动开火。按住画面拖动，战机跟随手指移动。手指挡住弹幕时，可以抬手换个位置继续拖，战机会留在原处等你。

**受击闪烁时短暂无敌。** 击落敌机还能为屏幕底部的护盾充能。充满 100 点后，护盾自动开启约 4 秒，进度条随时间回退。趁这段时间穿过弹幕拾取补给，护盾结束后再继续充能。

| 难度 | 同屏敌机上限 | Boss 出现条件 |
| --- | :---: | --- |
| [简单](app/src/main/assets/config/easy.properties) | 5 | 无 Boss，适合熟悉走位 |
| [普通](app/src/main/assets/config/medium.properties) | 7 | 每新增 1,200 分可出现一架 Boss |
| [地狱](app/src/main/assets/config/hell.properties) | 10 | 每新增 1,500 分可出现一架 Boss，生命值逐次增加 |

### 空中补给

| 道具 | 拾取效果 |
| :--- | --- |
| <img src="app/src/main/res/drawable-nodpi/pickup_health.png" width="24" alt="">　治疗 | 恢复 30 点生命值，上限 150 点 |
| <img src="app/src/main/res/drawable-nodpi/pickup_firepower.png" width="24" alt="">　散射 | 扇形火力覆盖前方，持续 8 秒 |
| <img src="app/src/main/res/drawable-nodpi/pickup_firepower_plus.png" width="24" alt="">　环射 | 向四周射击，持续 5 秒 |
| <img src="app/src/main/res/drawable-nodpi/pickup_bomb.png" width="24" alt="">　炸弹 | 清除敌方子弹，摧毁或损伤 Boss 以外的敌机 |
| <img src="app/src/main/res/drawable-nodpi/pickup_freeze.png" width="24" alt="">　冰冻 | 让敌方子弹和多数敌机停止移动。精英 Pro 减速，Boss 不受影响 |

单人模式可以暂停、继续或退出。右上角的喇叭可快速静音，首页 **设置 → 声音** 可分别调节总音量、背景音量和特效音量。

## 双人对战

**两人各自迎战敌机，最终得分高的一方获胜。** 右上角显示对手的实时分数和存活状态。先阵亡的一方可以看到对手继续得分，双方都阵亡后结算，同分为平局。联机时无法暂停。

先按 [联机部署指南](docs/multiplayer.md) 将两台设备连到同一个 Go 服务。各自设置不同的用户名，然后选择 **开始游戏 → 联机**。

- **随机匹配**　两人选择同一难度，配对成功后自动倒计时。结算后可以重新匹配。
- **好友房间**　房主选择 **创建房间** 和难度，分享六位房间码。好友选择 **加入房间** 并输入房间码，房主点击 **开始对战**。结算后双方都点 **再来一局**，即可与原对手再战。

房间码在开局前最多有效 10 分钟。正式开局后原码失效。如果想再战，请留在结算页。任一方上传成绩或离开结算页，都会取消再战邀请。

### 排行榜

点击首页 **排行榜**，选择 **本地** 或 **云端**，再切换难度。同一榜单中，每个用户名只保留最高分，同分时先达到该分数的玩家在前。长按记录可打开删除确认窗口。

单人结算时可选择保存到本地或上传到云端，联机正常结算后也可手动上传。两个榜单独立保存，本地记录不会自动上传。

## 开发指南

从一局游戏的执行顺序读代码。Android 客户端用 Java 实现，服务端用 Go 实现。

| 环节 | 代码入口 | 关键实现 |
| --- | --- | --- |
| 从首页进入游戏 | [MainActivity](app/src/main/java/edu/hitsz/activity/MainActivity.java) → [GameActivity](app/src/main/java/edu/hitsz/activity/GameActivity.java) | 菜单共享背景，游戏页负责倒计时、暂停和结算 |
| 更新与绘制 | [BaseGame](app/src/main/java/edu/hitsz/game/BaseGame.java) → [AircraftGame](app/src/main/java/edu/hitsz/game/AircraftGame.java) | 逻辑线程每 40 ms 更新一次，绘制线程读取快照并在 SurfaceView 上绘制，目标为 60 FPS |
| 生成与碰撞 | [工厂](app/src/main/java/edu/hitsz/factory/) · [战机与射击策略](app/src/main/java/edu/hitsz/aircraft/) · [子弹](app/src/main/java/edu/hitsz/bullet/) · [道具](app/src/main/java/edu/hitsz/prop/) | [配置文件](app/src/main/assets/config/) 控制关卡参数，道具改变武器或触发范围效果 |
| 画面与音频 | [Image](app/src/main/java/edu/hitsz/Image/) · [AudioManager](app/src/main/java/edu/hitsz/music/AudioManager.java) | 贴图和特效分层绘制，独立音频线程调度 MediaPlayer 和 SoundPool |
| 联机与结算 | [MatchClient](app/src/main/java/edu/hitsz/network/match/MatchClient.java) → [match](server/internal/match/) | OkHttp 和 Gorilla WebSocket 负责匹配、比分同步与再战 |
| 保存成绩 | [本地榜](app/src/main/java/edu/hitsz/rank/) · [CloudRankClient](app/src/main/java/edu/hitsz/network/rank/CloudRankClient.java) → [云榜](server/internal/rank/) | 本地使用 SQLite，云端通过 Gin 和 GORM 写入 MySQL |

在项目根目录使用 Bash 构建调试包、运行单元测试和静态检查。APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`。

```bash
bash ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

[服务端部署与真机调试](docs/multiplayer.md) · [系统架构](docs/multiplayer.md#系统架构) · [WebSocket 消息](docs/multiplayer.md#对战消息) · [云榜 API](docs/multiplayer.md#云排行榜)

## 开源协议

本项目的原创代码和文档采用 [MIT 许可证](LICENSE)。第三方依赖及第三方素材遵循各自的授权条款。
