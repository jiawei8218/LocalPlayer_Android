# 本地播放器 LocalPlayer

一个只属于自己的 Android 本地音乐 / 视频播放器：不登录、不收集数据、不后台上传播放记录。为 OPPO Find X5 / Find N5 折叠屏适配，地铁、飞机上也能安心听歌。

- 支持格式：MP3 / WAV / MP4（含 YouTube 下载的视频）
- 完全离线：媒体库、播放、队列、歌单都在本机完成
- 唯一联网场景：没有封面时，由你手动点击「获取封面」

## 界面截图

| 媒体库 | 播放页 |
| --- | --- |
| <img src="docs/screenshots/library.png" width="300" alt="媒体库" /> | <img src="docs/screenshots/player.png" width="300" alt="播放页" /> |

| 设置 | 折叠屏双栏 |
| --- | --- |
| <img src="docs/screenshots/settings.png" width="300" alt="设置" /> | <img src="docs/screenshots/foldable.png" width="300" alt="折叠屏双栏" /> |

> 截图中的歌曲为演示用音频。

## 功能

### 媒体库
- 通过系统文件选择器（SAF）授权文件夹，只读取你选中的目录，不申请存储权限
- 自动扫描 MP3 / WAV / MP4，按文件夹分组
- 底部胶囊导航：全部 / 音频 / 视频 / 文件夹 / 歌单
- 点击播放单个文件；右滑加入下一首；左滑从当前列表移除
- 长按进入多选：批量加入歌单、删除本地文件
- 明暗主题切换

### 播放
- 单一 ExoPlayer 实例承担音频与视频，支持后台播放、通知栏控制
- 视频可切到「仅音频」模式，息屏听
- 顺序 / 单曲循环 / 随机播放
- ±10 秒快进快退，倍速切换
- 睡眠模式：10 / 15 / 20 / 30 / 45 / 60 分钟后暂停，或播完当前文件后暂停
- 播放队列查看、跳转

### 歌单
- 多个自建歌单，支持拖动排序
- 当前播放的曲目不可拖动
- 删除歌单、批量加入

### 封面与播放页
- 优先读取音频文件内嵌封面
- 没有内嵌封面时显示「获取封面」按钮，点击后才联网搜索专辑封面，找不到再用歌手图片兜底
- 封面缓存到本机，之后离线也能显示
- 播放页信息分三行：歌名（自动缩放尽量一行）/ 演唱者 / 专辑 · 年代
- 播放页背景可选：纯色 / 浅色音乐符号水印 / 自定义图片，透明度可调

### 折叠屏
- 展开后自动切换左右双栏：左侧文件夹 / 歌单，右侧曲目列表
- 长按中间分隔条拖动调宽，宽度记忆

## 技术栈

- Kotlin + Jetpack Compose + Material 3
- Media3（ExoPlayer + MediaSessionService）
- Room + KSP
- MVVM + Kotlin Coroutines / StateFlow
- 手写 `HttpURLConnection` 请求在线封面，无第三方网络库

## 构建

环境要求：

- JDK 17
- Android SDK 34（minSdk 26 / targetSdk 34）

在项目根目录创建 `keystore.properties`（已加入 `.gitignore`）：

```properties
storeFile=keystore/localplayer.jks
storePassword=你的密码
keyAlias=你的别名
keyPassword=你的密码
```

然后构建：

```bash
./gradlew assembleRelease
```

未配置签名时可直接运行 Debug 版本：

```bash
./gradlew assembleDebug
```

## 隐私说明

- 无账号、无统计 SDK、无广告
- 默认完全不联网；仅当你在播放页手动点击「获取封面」时，才会带着歌曲标题请求 Deezer / iTunes 的公开搜索接口
- 自定义背景图会复制到应用私有目录，不上传

## 说明

个人自用项目，主要用于学习和日常使用，不保证通用性。欢迎参考代码，但请自行承担使用风险。
