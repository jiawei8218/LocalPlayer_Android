# 本地播放器 LocalPlayer

一个只属于自己的 Android 本地音乐 / 视频播放器，也是一台离线的专注与冥想工具：不登录、不收集数据、不后台上传播放记录。为 OPPO Find X5 / Find N5 折叠屏适配，地铁、飞机上也能安心听歌、专注或练一段冥想。

- 支持格式：MP3 / WAV / MP4（含 YouTube 下载的视频）
- 完全离线：媒体库、播放、队列、歌单、白噪音、冥想课程与背景音乐都在本机完成
- 唯一联网场景：没有封面时，由你手动点击「获取封面」

## 界面截图

| 本地媒体 | 播放页 | 专注模式 |
| --- | --- | --- |
| <img src="docs/screenshots/library.png" width="240" alt="本地媒体" /> | <img src="docs/screenshots/player.png" width="240" alt="播放页" /> | <img src="docs/screenshots/focus.png" width="240" alt="专注模式" /> |

| 冥想模式 | 引导练习 | 折叠屏双栏 |
| --- | --- | --- |
| <img src="docs/screenshots/meditation.png" width="240" alt="冥想模式" /> | <img src="docs/screenshots/meditation-guide.png" width="240" alt="引导练习" /> | <img src="docs/screenshots/foldable.png" width="240" alt="折叠屏双栏" /> |

> 截图中的歌曲为演示用音频。

## 功能

### 媒体库
- 通过系统文件选择器（SAF）授权文件夹，只读取你选中的目录，不申请存储权限
- 自动扫描 MP3 / WAV / MP4，按文件夹分组
- 底部胶囊导航：全部 / 音频 / 视频 / 文件夹 / 歌单
- 点击播放单个文件；右滑加入下一首；左滑从当前列表移除
- 长按进入多选：批量加入歌单、删除本地文件
- 明暗主题切换；顶部标题栏固定，列表从下方穿过并柔和虚化（毛玻璃）
- 长文件名统一两行显示、尾部省略，列表行高整齐

### 专注模式（白噪音 / 自定义声音）
- 顶栏胶囊在「本地媒体 / 专注模式 / 冥想模式」三个栏目间切换，互不打断播放状态
- 两个声音栏目，同屏切换：
  - **自然白噪音**：雨声、雷雨、海浪、森林、篝火、咖啡馆、风扇、白噪音、粉红噪音、棕噪音、夜晚虫鸣，共 11 种
  - **自定义声音**：从本机导入任意音频（mp3 / m4a / flac / wav 等），导入后与内置声音一样点一下就循环播放，支持随时移除
- 白噪音全部由代码实时合成，24 秒无缝循环，首次点击时生成并缓存，不依赖网络
- 自定义声音走系统文件选择器（SAF）并保留读取授权，重启应用后依然可用，音频不会被复制或上传
- 专注计时：不限时 / 15 / 30 / 45 / 60 / 90 分钟，或自定义 1–240 分钟；到点自动暂停
- 音量单独可调，上次使用的声音（含导入音频）、音量、时长都会记住
- 专注声音与音乐互斥：开始专注声音会接管播放器，选择音乐会结束专注计时，不会误暂停音乐

### 冥想模式（四阶段 · 打卡进阶）
- 按「由易到难」分成 4 个阶段、12 个条目，单次练习 10–20 分钟，一天一节刚刚好

| 阶段 | 天数 | 条目 | 训练目标 |
| --- | --- | --- | --- |
| 起点 · 回到呼吸 | 第 1–3 天 | 什么是正念冥想（阅读）· 十分钟呼吸锚定（10 分钟）· 身体与坐姿（12 分钟） | 能把注意力放回呼吸 1 分钟以上 |
| 基础 · 与身体连接 | 第 4–6 天 | 走神不是失败（阅读）· 全身扫描（15 分钟）· 声音与空间（15 分钟） | 完成一次完整身体扫描 |
| 进阶 · 念头与情绪 | 第 7–9 天 | 情绪不是敌人（阅读）· 标记念头（15 分钟）· 容纳情绪（18 分钟） | 情绪升起时能观察到它 |
| 深入 · 慈心与日常 | 第 10–12 天 | 把觉察带回生活（阅读）· 慈心练习（18 分钟）· 开放觉察（20 分钟） | 把觉察带回日常生活 |

- 阶段顺序参考 Headspace Basics 1–3、Medito 免费入门课与 MBSR 八周训练（身体扫描 → 坐姿呼吸 → 念头与情绪 → 开放觉察）
- **打卡与解锁**：完整练完一次练习（计时归零）或读完一节内容即可打卡；前一阶段全部完成，才会解锁下一阶段
- 练习中途结束不算打卡，只保留已练过的时间
- 引导练习是全屏的：倒计时环 + 4 秒吸 / 6 秒呼的呼吸圆 + 逐句提示语，可暂停、可随时结束
- 每节练习可以单独挑背景音，也可以选「安静」完全不配音
- 顶部进度卡显示当前阶段、总进度、累计练习分钟、连续打卡天数与最近 7 天打卡点
- **自由聆听**：8 首内置氛围音乐随时可放，音量单独可调，与课程进度无关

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
- 白噪音用 Kotlin 直接合成 PCM 并写成 WAV 缓存；氛围音乐以 `assets/focus` 与 `assets/meditation` 的形式随 APK 分发，通过 `asset:///` 直接交给 ExoPlayer
- 自定义声音用 `OpenDocument` + `takePersistableUriPermission` 持久化授权，只记录 URI 与显示名
- 冥想打卡进度（已完成条目、打卡日期、累计分钟）存在 `SharedPreferences`，无需数据库迁移
- 引导练习的倒计时与呼吸动画基于 `SystemClock.elapsedRealtime()` 与 `withFrameMillis`，不依赖音频时长
- 毛玻璃顶栏用 `GraphicsLayer` 降采样模糊实现，不依赖 `RenderEffect`，各系统版本表现一致

## 素材与许可

氛围音乐均来自 [Wikimedia Commons](https://commons.wikimedia.org/) 与 [incompetech.com](https://incompetech.com/)，按原授权署名使用：

| 曲目 | 作者 | 许可 |
| --- | --- | --- |
| Spiritual Ambient | MusicLFiles | CC BY 4.0 |
| Placid Ambient | MusicLFiles | CC BY 4.0 |
| Meditation Impromptu 01 | Kevin MacLeod（incompetech.com） | CC BY 3.0 |
| Monday Meditation | Wayne Kinos | CC BY 4.0 |
| Meditation Impromptu 02 | Kevin MacLeod（incompetech.com） | CC BY 4.0 |
| Lightless Dawn | Kevin MacLeod（incompetech.com） | CC BY 4.0 |
| Perspectives | Kevin MacLeod（incompetech.com） | CC BY 4.0 |
| Spacial Harvest | Kevin MacLeod（incompetech.com） | CC BY 4.0 |

原始文件已转码为 56 kbps 立体声 AAC（`.m4a`）以控制安装包体积，较长的曲目截取前 8 分钟并做淡出处理。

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
- 白噪音全部在本机实时合成，内置音乐与冥想课程随 APK 分发，均不下载、不上传任何声音数据
- 自定义声音只读取你自己选择的那几个文件，URI 与文件名存在本机偏好设置里，音频不会被复制到别处

## 说明

个人自用项目，主要用于学习和日常使用，不保证通用性。欢迎参考代码，但请自行承担使用风险。
