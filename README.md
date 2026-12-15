# 酒店点播

> 面向酒店、民宿、公寓客房电视的点播 / 直播 APK。出厂即内置配置，遥控器可直接上手，不向使用者暴露节目源地址。

---

## 简介

「酒店点播」是在 [q215613905/TVBoxOS](https://github.com/q215613905/TVBoxOS) 基础上定制的客房影音应用，供酒店/民宿在电视或盒子上部署。与普通 TVBox 不同，本项目的目标是**开箱即用、少设置、少维护**：

- 点播配置与直播清单在首次启动时预置，用户无需手动填写配置地址
- 首页只保留直播、搜索、推送、设置四个入口
- 默认设置按客房场景预置，且只在首次安装时写入，之后不覆盖用户手动调整
- 通过 Gitee Release 静默检查更新，只识别本应用的 `vod-v` 标签
- 正式签名，便于后续统一升级

> 节目源地址不在本 README 中公开，也不建议在 issue 中讨论。

---

## 当前版本

| 项目 | 值 |
| --- | --- |
| 应用名 | 酒店点播 |
| 包名 | `com.Alang.VOD` |
| versionName | `1.6.9` |
| versionCode | `169` |
| 最低系统 | Android 5.0（API 21） |
| 发布通道 | Gitee `ddon900/VOD` Release，tag 前缀 `vod-v` |
| 源码仓库 | `github.com/ddon900/VOD` |

---

## 功能定制

- 启动图标：替换为 X 形渐变图标，五档密度资源位于 `app/src/main/res/drawable-*/app_icon.png`
- 首页顶栏：站点名后依次放置直播 / 搜索 / 推送 / 设置，右端仅显示时钟
- 按钮样式：胶囊背景 `res/drawable/shape_top_shortcut.xml`，高度 60mm，圆角 30mm
- 默认设置：播放器 EXO、硬解码、TextureView、去广告、自动换线、聚合搜索等按客房场景预置
- 内置播放器：EXO 内核升级到 AndroidX Media3 1.8.0（原 ExoPlayer 2.19.1），保留字幕延迟、卡顿自动重载、音轨记忆、轨选择等定制；IJK 内核保留作为软解回退
- 最低系统由 Android 4.4 提升到 Android 5.0（Media3 要求）
- 自动更新：`UpdateManager.java` 拉取 Gitee `ddon900/VOD` 的 releases，仅处理 `vod-v` 前缀且附件名含「酒店点播 / 酒店影音 / VOD」的包
- 关于页：显示版本号「酒店点播 v1.6.9」

---

## 目录中的关键文件

| 文件 | 作用 |
| --- | --- |
| `app/build.gradle` | 包名、版本、签名、输出文件名 |
| `player/build.gradle` | 内置播放器内核版本（Media3 1.8.0） |
| `app/src/main/java/.../base/App.java` | 首次启动预置配置与出厂默认设置 |
| `app/src/main/java/.../util/HawkConfig.java` | 默认项常量 |
| `app/src/main/java/.../util/UpdateManager.java` | Gitee 自动更新逻辑 |
| `app/src/main/java/.../ui/activity/HomeActivity.java` | 顶栏按钮、时钟与焦点导航 |
| `app/src/main/res/layout/activity_home.xml` | 首页顶栏布局 |
| `app/src/main/res/layout/dialog_about.xml` | 关于页版本文字 |
| `app/src/main/res/values/strings.xml` | 应用名 |

---

## 构建

环境要求：

- JDK 17
- Gradle 7.5（wrapper 会自动下载）
- Android SDK，含 platform android-35 与 build-tools 33.0.1（Media3 1.8.0 要求 compileSdk 35）
- 本地签名文件 `vod-release.jks` 与 `vod-key.properties`（均不入仓库）

构建 release 包：

```bash
JAVA_HOME=/path/to/jdk-17 ./gradlew assembleJava32Release --no-daemon
```

产物位置：

```
app/build/outputs/apk/java32/release/酒店点播-1.6.9.apk
```

签名文件故意不提交到仓库。若需要自行构建正式包，请按 `vod-key.properties` 中约定的键名配置自己的 keystore。

---

## 发版流程

1. 在源码中递增 `versionCode` 与 `versionName`，同步关于页文字 `dialog_about.xml`
2. 编译 release 包，确认输出文件名与版本号一致
3. 在 Gitee `ddon900/VOD` 创建 Release，tag 必须为 `vod-v<版本号>`，例如 `vod-v1.6.9`
4. 把 APK 作为**第一个附件**上传，附件名保持「酒店点播-<版本号>.apk」
5. 同步更新源码仓库与 Gitee `ddon900/VOD` 的 README 版本表
6. 客户端启动后会检查更新；当前版本与服务器一致时不会弹窗

### 发布仓库分工

| 应用 | 发布仓库 | tag 前缀 |
| --- | --- | --- |
| 酒店点播 | Gitee `ddon900/VOD` | `vod-v` |
| 酒店直播 | Gitee `ddon900/hdtv` | `v` |

`ddon900/hdtv` 上保留的 `vod-v1.6.9` 仅用于让仍在 1.6.8 的存量设备完成一次升级，之后客户端会改查 `ddon900/VOD`。后续新版本只发在 `ddon900/VOD`，不要在 `hdtv` 再新增 `vod-v` 包，避免两个仓库版本号不同步导致客户端读到旧版本。

---

## 安装提醒

- 同版本 APK 直接覆盖会被 Android 拒绝，需先卸载旧版或确保 versionCode 递增
- 新包必须继续使用 `vod-release.jks` 同一签名，否则无法自动升级
- 应用内不显示配置地址，也不要在客房电视的设置页手动改动内置配置

---

## 许可与致谢

本项目基于 q215613905/TVBoxOS 定制，版权归各自上游作者所有。酒店场景定制部分供阿朗集团内部部署与维护使用。
