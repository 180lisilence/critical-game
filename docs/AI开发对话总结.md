# 《重生之满级暴击》AI 开发对话总结

> 本文凝结本工程从立项到 vc17 期间，AI 协作开发过程中的决策记录、关键对话结论、踩坑经验与可复用方法，供后续接手（人 / AI）快速理解「为什么这么做」。
> 工程根：`E:\new-address\17重生之满级暴击`　|　包名 `com.yunluhezi.maxcrit`　|　仓库 `180lisilence/critical-game`

---

## 一、协作模式与工作约定

1. **平台优先级**：Android 优先，Windows 端复用同一 core；联机后置。核心业务全部写在平台无关的 `core` 模块，`android` / `desktop` 只做启动器与平台桥接。
2. **配置驱动**：技能、怪物、装备、天赋、成就、解锁规则全部 JSON 驱动，不硬编码数值；改动数值优先改配置表，再考虑代码。
3. **自测先行**：gdx 无 headless backend artifact，自建无头自测夹具；每轮代码改动先 `:core:compileJava` 0 错误，再跑无头自测全绿，最后才出 release 包。
4. **证据分级**：编译通过、无头断言、资源解码、上机实测分别标注；未上机项如实列出，不记作已验。release 包不可调试，链路验证以编译 + 无头断言 + 资源解码覆盖，缺的实机证据明确写进遗留清单。
5. **发版闭环**：改动后升 versionCode/versionName → assembleRelease → apksigner 验签 → 主源投递 + GitHub/Gitee 归档 → 兜底清单 / 官网两页同步 → 两仓推送。构建产物、签名库 / 口令、素材中间产物不入库。
6. **只动该动的层**：UI 修复只改 UI 层，不碰存档编解码、战斗数值与配置接入白名单；未定型数值不引入回归。

---

## 二、关键决策与结论

### 2.1 技术选型
- **引擎**：LibGDX 1.12.1（Java），跨平台 2D 独立游戏；不移植、不复用其他游戏资源，自有世界观、数值、美术、养成体系。
- **依赖本地化**：为脱离 Gradle 依赖解析、锁定版本，gdx 全家桶直连 `libs/` 文件依赖；代价是 `files(...)` 不具备传递依赖，引擎拆分出去的类需要自行补齐。
- **素材路线**：95 张 UI 成品稿做「底板 + 动态数据层」——图做背景，数值 / 列表 / 按钮用代码动态绘制；缺失素材以立绘 + 缩放旋转 + 程序化圆形贴图替代。
- **音频分流**：短音效 `.wav`（SoundPool，可并发叠加），长循环 BGM `.ogg`（MediaPlayer），由扩展名自动分流，不能混格式。

### 2.2 架构约定（已固化到代码）
- **双坐标系分离**：世界相机（跟随玩家）与固定 UI 视口 `uiVp`（1280×720 FitViewport）分开；UI 绘制与 UI 命中判定必须用同一个 Viewport，保证「所见即所点」。
- **世界层与资源层解耦**：`BattleWorld` 是纯世界模拟，不持有 GameAssets；音效 / 表现通过 `Runnable` 事件回调，由 Screen 注入播放。
- **对象池强制**：子弹、怪物、召唤物、特效、经验球强制走 `Pool<T>`，禁止频繁 `new`；复用前必须全量重置运行时状态。
- **存档确定性**：存档 CRC 不能用 gdx Json 的序列化字符串（含注入元信息、非字节稳定）；必须手写确定性编解码，写入与校验共用同一规则。

### 2.3 核心玩法定位
- 自研满级暴击乘区：伤害围绕暴击率、爆伤、暴击回溯、超额暴击阈值设计，主打爆发爽感。
- 回溯印记重生：每局无论成败都给永久属性，贴合「重生」主题，是长期成长货币。
- 五流派原创：暴击瞬杀 / 极速连打 / 虚空召唤 / 壁垒生存 / 重生回溯。

---

## 三、典型问题与解决思路（可复用方法）

### 3.1 先取真实崩溃栈，再定位，不猜
- 多轮排查失败的直接原因是 adb 端口找错（MuMu 实例端口 7555，不是 5555/16384/62001）。连上后立刻拿到 `NoClassDefFoundError` 真实栈。
- 判读顺序：崩溃栈 → 根因类 → 依赖完整性扫描（jar/aar 引用完整性，按命名空间区分引擎缺口与外部第三方依赖）→ 确认真实缺失类只有 1 个 → 补类。
- 早期日志里的 NPE（`AndroidInput.onResume() on a null object reference`）是二次症状，不是根因；根因是上游 `initialize()` 中断导致 input 恒 null。

### 3.2 计时 / 状态类 bug：「到点」与「重置」分离
- 刷怪死锁的根因：同一个浮点计时器既判「到点」又被立刻重置，判断永远看到正数。最终方案是引入独立布尔标志 `spawnReady`：update 只置位，markSpawned 才重置。
- 同类教训：共享状态被两个判断竞争时，拆成显式标志位，不要依赖瞬时值。

### 3.3 数值爆炸：改「基础值 × 倍率」重算模型
- 技能叠加曾出现生命平方暴涨、累计值重复乘进 stats、攻速指数增长、经验收益平方。
- 修法：保存基础值快照（`baseAttackSpeed/baseMoveSpeed/baseDamageReduction/baseMaxHp`），每次重算从基础值 × 倍率，不在累计值上反复叠加；`addExp` 只加裸值，倍率统一在掉落处生效一次。

### 3.4 体积治理：先验证可行性，再批量转码
- UI 底板转 JPEG 前，先在桌面解出 native dll `System.load`，用 Pixmap 实测解码；解析 Android `libgdx.so` ELF 符号表与 stb_image 特征字符串，确认 Android 端含 JPEG 解码器；逐张校验 alpha 恒 255 才安全转 JPEG。
- 图标需要透明通道，保留 PNG；LRU 缓存只统计 `ui_screen_*` 自身数量，不能把图标计入淘汰预算。

### 3.5 字体闭环：字表扫描 + 去黄底
- 中文字体自动扫描源码字符串字面量 + JSON 全文生成字表，补齐符号与全角标点；空格 advance 用实测 `font.getlength(' ')`。
- 重生成 `deskhan.fnt/deskhan.png` 后必须再跑去黄脚本（按 B 通道重建 mask 去黄底），否则黄色实心底会复发。

### 3.6 依赖不通时的替代路径
- Maven 全通道实测不可达（连接重置 / 网关 404 伪造页）；用必然存在的 `gdx-1.12.1.jar` 做校准，若它也 404 就是通道封死而非路径错误。
- 下载不到拆分 artifact 时，从 gdx 字节码反编译提取 API 契约，在项目内自建等价类，去掉对缺失 commons 模块的依赖，平台判定内联。

---

## 四、踩坑清单（环境 / API / 工具）

### 4.1 环境与工具链
- JDK：`D:\TOOL\jdk`（21）；PATH 上的是坏 JRE1.8 桩，必须显式指定 `JAVA_HOME`。
- Gradle：工程内无 `gradlew`，用 `E:\tool\gradle-8.9\bin\gradle.bat`；一律 `--no-daemon`，避免 daemon 端口冲突导致编译静默不执行、跑旧 class。
- AGP 拒绝中文路径：`gradle.properties` 设 `android.overridePathCheck=true`。
- adb daemon 在命令间被回收，每条命令需在同一 shell 内先 `adb connect`。
- 崩溃栈落盘：`/sdcard/Android/data/com.yunluhezi.maxcrit/files/crash.log`；启动阶段日志同目录 `boot_trace.txt`。

### 4.2 LibGDX API 坑（都踩过）
- `SpriteBatch` 没有 `getTexture()`，也没有 `drawCircle()`（那是 ShapeRenderer 的）→ 自建 `util/Ui`：1×1 白纹理画矩形，程序化柔边圆贴图画圆。
- `Viewport` 没有 `unprojectX/Y` → `util/Ui.toWorld/toWorldX/toWorldY` 基于 `camera.unproject(Vector3)` 实现。
- `JsonValue` 没有 `asArray()`，但本身实现 Iterable，直接 for-each。
- `com.badlogic.gdx.utils.Array.addAll()` 只接受 Array 或数组，不接受 List。
- 自定义 `AssetManager` 与 gdx 同名 → 改名 `GameAssets`。
- `Array.size` 是公有字段，不是方法。
- `AndroidApplication` 1.12.1 没有 `createConfig()` 钩子，须用 `initialize(listener, config)` 传配置。

### 4.3 素材与音频坑
- libsndfile 的 Vorbis 编码会无响应挂死，BGM 实际是直拷原始 ogg 字节 + 改名，未重编码；系统无 ffmpeg。
- SoundPool 对短音效数量有上限（部分低端机约 32 路），24 个 wav 需真机确认并发不被截断。
- 素材中间产物（切图 / 选图 / Alpha 底图）运行时与打包均不引用，磁盘保留供生产脚本使用，但不进 git 跟踪。

### 4.4 已验证做不通的方向（别再重复尝试）
- SDK 模拟器 `yunlu_api34` + swiftshader_indirect 软件渲染，在本机连续两次崩溃退出，无法稳定跑战斗 / 界面场景。
- Maven 中央仓 / 阿里云 / 腾讯 / 华为镜像均不可达（见 3.6）。
- `SharedLibraryLoader` 在官方 `libgdx/libgdx` 的 1.11.0–1.13.0 树里都没有；真实位置在 `libgdx/gdx-jnigen`，但已是新包名且依赖 jnigen-commons，不能直接用。

---

## 五、配置与数值白名单（改动时勿破坏）

- 怪物 ai：`chase/strafe/charger`；affix 白名单 `swift/shield/split/resist/explode`。
- 装备槽位：`weapon/helmet/cape/amulet/boots/ring`；套装 `set_crack/set_void/set_dawn/set_stalker/set_ember`。
- 属性基线：critRate 4~35、critDamage 10~120、attack 0~12、hp 0~50、moveSpeed 0~25；quality 2~5。
- 成就 / 解锁 metric 白名单：`totalRuns、maxTowerFloor、biggestCrit、biggestDamage、echoMarks、unlockedEquips、talents、clearedStages`；op `>=`/`>`/`==`。

---

## 六、UI 复测方法论

1. **坐标映射**：设计 1280×720（`BaseScreen.uiVp`，FitViewport）→ 设备帧按 `scale = min(帧宽/1280, 帧高/720)` 换算，水平 letterbox 偏移 `ox = (帧宽 − 1280×scale)/2`；设备 Y = 帧高 − scale×设计 Y（截图 Y 向下，LibGDX Y 向上）。
2. **自绘界面抓不到控件**：界面是自绘 GL/Canvas，`uiautomator dump` 抓不到游戏内控件；只能按源码按钮矩形 + 映射点击后截图观察。
3. **基线先行**：先抓每屏真实基线截图 → 列实测问题与定位（文件 / 行号 / 矩形 / 字号）→ 改代码 → 编译回归 → 装机复测出修复后截图对照。
4. **产物标注**：每个截图 / 产物标注生成时间、对应进度、真实作用占比；过程 probe 图与重复图留本地，不擅自清理。
5. **问题分级**：🔴 视觉重叠 / 溢出阻断；🟠 贴边 / 间距偏紧，可读不阻断；🟡 轻微观感。核实为误报的问题撤销不改（如商店描述贴边经截图核实间距充足）。

---

## 七、遗留对话结论（待后续跟进）

- **真机 activity 无法拉起**：包已 install Success，但 `monkey` 与显式 `am start` 均找不到 launcher activity；`resolve-activity` / PM 刷新 / activity 类名隔离配置待进一步 `dumpsys` 核实。
- **同版本误弹更新**：本机版本与清单版本相等时按 `check()` 的 `info.versionCode > cur` 逻辑不应触发 NOTICE，实测仍进入下载态；`AndroidUpdateBridge.getInstalledVersionCode()` 读取 / 清单缓存 / 回退源版本号待复核。
- **下载偏慢**：单线程 `HttpURLConnection`、64KB 缓冲，无分段 / 多线程 / 断点续传；42.5MB 全包实测约 36KB/s。
- **未走 vc17 正式发版闭环**：release 包已编译验签，待复测通过后投递主源、归档镜像、同步官网与兜底清单。

---

## 八、协作经验沉淀

- **先摸底再动手**：开工先核对当前环境（env / 设备 / 版本 / 产物 / 仓库），按目标文件所在环境切换，不等提醒；跨轮次续做复用已加载上下文直接推进。
- **不虚构结果**：未执行的步骤写「未执行」并给出下一条可复现命令；不编造哈希、HTTP 响应、偏移、补丁或验证结论。
- **改动可回溯**：构建产物、签名材料、临时脚本不入库；文档台账入库，截图原件留本地；历史大对象从提交中剥离，`.git` 体积可控。
- **回归覆盖**：每轮新增玩法补对应无头用例；存档新字段必须带默认值，保证旧档 CRC 不误判。
