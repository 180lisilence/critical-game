# 重生之满级暴击（MaxCrit）

> Slogan：重生归零，暴击满级，每一次重来都是更强的自己
> 开发者：云麓盒子　|　引擎：LibGDX 1.12.1（Java）　|　平台：Android 优先，Windows 复用同一 core
> 包名：`com.yunluhezi.maxcrit`　|　市场编号：3　|　当前版本：versionCode 17 / versionName 1.2.8
> 仓库：https://github.com/180lisilence/critical-game 　|　官网：`游戏官网/`（独立仓 `maxcrit-site`）

## 一、项目简介

一款单机 2D 肉鸽割草（roguelike）游戏。摇杆走位、自动锁敌、击杀掉经验、升级三选一构筑流派、波次推进到 BOSS，结算发放「回溯印记」做局外永久养成；主打自研的满级暴击乘区与回溯重生机制。深空暗黑幻想风格，星空底色、金色暴击跳字、霓虹蓝紫流光特效。

**核心循环**：进入对局 → 走位拉扯 → 自动武器锁敌 → 经验升级三选一 → 精英 / BOSS 战拾取突破晶 → 结算资源与回溯印记 → 局外养成变强 → 挑战更高层数。

## 二、工程结构

```
E:\new-address\17重生之满级暴击\
├── core/                 平台无关主逻辑（Android / Windows 共用）
│   └── src/main/java/com/yunluhezi/maxcrit/
│       ├── core/         MaxCritGame 主类、PlatformBridge 平台桥
│       ├── asset/         GameAssets 资源管理（LRU 缓存、音效/BGM 加载）
│       ├── config/       ConfigHub + SkillDef/MonsterDef/EquipDef/TalentDef/StageDef
│       ├── save/         SaveManager（CRC 校验存档）、MetaProgress（养成→面板换算）、AchievementSystem
│       ├── update/       UpdateChecker / UpdateDialog / UpdateBridge（统一更新器客户端）
│       ├── battle/       BattleWorld 战斗核心
│       │   ├── entity/   玩家 / 怪物 / 子弹 / 经验球 / 召唤物
│       │   ├── wave/      WaveManager 波次与难度膨胀
│       │   ├── skill/    SkillSystem 三选一抽取
│       │   ├── damage/   DamageCalculator 满级暴击乘区
│       │   └── pool/     Pools 对象池
│       ├── ui/           Hud、VirtualJoystick、SkillChoiceDialog、TutorialGuide、各弹窗公共组件
│       ├── screen/       Menu / Game / Tower / Talent / Bag / Role / Collection / Shop / Achievement / DailyRank
│       └── util/         Ui（白纹理/圆形/坐标换算）、Colors
├── android/              Android 启动器（applicationId: com.yunluhezi.maxcrit）
├── desktop/              Windows 启动器（lwjgl3）
├── assets/               运行时资源
│   ├── textures/icons/   图标 / 立绘 / 特效（512→256px PNG8）
│   ├── textures/ui/      UI 成品底板（1280×720 JPG）
│   ├── ui/font/          deskhan.fnt + deskhan.png（中文 BitmapFont）
│   ├── config/           skill / monster / equip / talent / achievement / unlock 六张 JSON 表
│   └── sound/            24 个 wav 短音效 + 5 个 ogg 循环 BGM
├── libs/                 本地离线依赖（gdx 1.12.1 全家桶，直连文件依赖）
├── tools/                资源管线、无头自测夹具、归档/核验脚本
├── docs/                 开发记录、方向展望、UI 审计台账等文档
└── 游戏官网/              GitHub Pages 单页官网（独立 Git 仓，不进主仓提交）
```

## 三、构建命令

工程内无 `gradlew`，统一使用本机 Gradle 8.9；构建一律加 `--no-daemon`，避免 daemon 端口冲突导致静默跑旧 class。

```powershell
$env:JAVA_HOME="D:\TOOL\jdk"
$env:ANDROID_HOME="D:\Android\Sdk"

# 1. core 逻辑回归（0 错误）
E:\tool\gradle-8.9\bin\gradle.bat :core:compileJava --no-daemon

# 2. Android 正式包（自有证书签名，口令走本地 signing.properties，已 gitignore）
E:\tool\gradle-8.9\bin\gradle.bat :android:assembleRelease --no-daemon
# 产物：android/build/outputs/apk/release/android-release.apk

# 3. Windows 桌面版
E:\tool\gradle-8.9\bin\gradle.bat :desktop:run --no-daemon
```

> 工程路径含中文，`gradle.properties` 已设 `android.overridePathCheck=true`。
> gdx 依赖为 `files(...)` 直连，不具备传递依赖；LibGDX 1.12.1 拆分出去的 `SharedLibraryLoader` 已在 core 内自建等价类补齐。

### 无头逻辑自测

```powershell
javac -encoding UTF-8 -cp "core/build/classes/java/main;libs/gdx-1.12.1.jar;libs/gdx-freetype-1.12.1.jar" `
  -d tools/headless/out tools/headless/HeadlessHarness.java
java -cp "tools/headless/out;core/build/classes/java/main;libs/gdx-1.12.1.jar;libs/gdx-freetype-1.12.1.jar" `
  HeadlessHarness "E:\new-address\17重生之满级暴击"
```

gdx 无 headless backend artifact，自测夹具用 `java.lang.reflect.Proxy` 动态代理实现 `Gdx.app`，匿名类实现 `Gdx.files`（internal→工程 `assets/`，local→临时目录）。当前无头自测 132 例全过。

## 四、核心机制

### 1. 满级暴击乘区（`battle/damage/DamageCalculator.java`）

```
最终伤害 = 基础攻击
         × 流派倍率 × 神装套装系数 × 符文增幅 × 回溯印记加成 × 天赋/局内被动
         × 暴击判定系数 × 满级超额暴击系数
```

- 暴击判定：`roll(0~100) < 暴击率`（已扣除目标暴击抗性）。
- 暴击回溯：命中后回血 `基础攻击×2%`，缩减技能 CD 0.15s。
- 满级暴击：暴击率 ≥ 85% **且** 爆伤加成 ≥ 150% 时，暴击命中额外触发范围冲击波（2.5 倍伤害）。
- 阈值常量在 `DamageCalculator.OVER_CRIT_CRIT_RATE` / `OVER_CRIT_DAMAGE_BONUS`。

### 2. 回溯印记重生（`save/MetaProgress.java`）

每枚印记永久 +1.5% 暴击率、+4% 爆伤，无论通关失败都发放，是「每一局都更强」的货币。

### 3. 养成闭环

| 系统 | 位置 | 说明 |
|---|---|---|
| 回溯印记 | SaveManager.echoMarks | 暴击率 / 爆伤永久加成 |
| 神装 6 部位 | weapon/helmet/cape/amulet/boots/ring | 2/4/6 件激活套装（裂隙/虚空/破晓/追猎/炎烬） |
| 暴击符文 | SaveManager.runes | 每枚 +1.5% 暴击率、+5% 爆伤 |
| 觉醒天赋树 | 瞬杀 / 永续 / 神佑三系 | 消耗天赋点，前置节点解锁，含高阶节点 |
| 双轨货币 / 商店 / 锻造 | 局内通货 + 局外养成货币 | 商店选购、强化升星、失败保底 |
| 成就 / 解锁 | AchievementSystem | 8 条成就、18 条装备解锁规则，配置驱动并持久化 |

### 4. 战斗循环

摇杆走位 → 自动武器按「距离优先」锁敌 → 击杀掉经验球 → 满经验弹出**三选一**（稀有度影响权重）→ 波次推进（小怪 → 精英 → BOSS）→ BOSS 掉**暴击突破晶** → 结算发放回溯印记。

## 五、配置基线（vc17/1.2.8 本地实测）

| 配置表 | 条目数 |
|---|---|
| skill（技能） | 44 |
| equip（神装） | 18 |
| monster（怪物） | 16 |
| talent（天赋） | 12 |
| achievement（成就） | 8 |
| unlock（解锁规则） | 18 |

**配置接入硬约束**（改动时勿破坏）：
- 怪物 ai 仅 `chase/strafe/charger`；affix 白名单 `swift/shield/split/resist/explode`。
- 装备槽位 `weapon/helmet/cape/amulet/boots/ring`；套装 `set_crack/set_void/set_dawn/set_stalker/set_ember`。
- 属性基线：critRate 4~35、critDamage 10~120、attack 0~12、hp 0~50、moveSpeed 0~25；quality 2~5。
- 成就 / 解锁 metric 白名单：`totalRuns、maxTowerFloor、biggestCrit、biggestDamage、echoMarks、unlockedEquips、talents、clearedStages`；op `>=`/`>`/`==`。

## 六、素材与音效

- **UI 底板**：1280×720 JPG（q90，4:4:4 无色度抽样，PSNR 39.5 dB）；图标保留透明 PNG 缩到 256px。
- **中文字体**：`tools/build_assets.py` 自动扫描源码字符串字面量 + JSON 全文生成字表；重生成 `deskhan.fnt/deskhan.png` 后必须再跑去黄脚本 `tools/fontgen/deyellow_run.py`（按 B 通道重建 mask 去黄底）。
- **音效**：`assets/sound/` 24 个 `.wav`（SoundPool，可并发叠加）+ 5 个 `.ogg`（MediaPlayer，长循环 BGM），全部 CC0（Kenney Sci-Fi / Kenney RPG Audio / OpenGameArt Dark Sci-Fi）。`GameAssets.loadSounds()` 按扩展名分流：wav→Sound，ogg→Music，不能混。
- 调用范式：`game.assets.play("sfx_critical_hit", 0.8f)`、`game.assets.playMusic("bgm_menu", 0.5f)`。World 层不直接持有 GameAssets，沿用 `Runnable` 回调由 Screen 注入播放，保持世界层与资源层解耦。

## 七、更新分发链路

- **主源**：阿里云 ECS `59.110.105.227`（`lizyi.asia:8443`），APK 投递 `/www/wwwroot/updater/inbox/`，命名 `3_com.yunluhezi.maxcrit_<code>_<ver>.apk` + 同名 `.json` sidecar，只增不删。
- **兜底**：客户端双源清单有序回退，主源拉取失败回退仓库内静态清单 `updater-manifest.json`，下载阶段再切 GitHub Release 资产兜底。
- **归档**：GitHub Release 逐版本归档 APK；Gitee 归档脚本仅上传 Release 附件，不传源码仓。
- **发版惯例**：改动后升 `android/build.gradle` 的 versionCode/versionName → 出 release 包 → apksigner 验签 → 主源投递 + GitHub/Gitee 归档镜像 → 兜底清单 / 官网两页同步 → 两仓推送。

## 八、已知限制与未实装项

- **联机**：`network` 包为空；文案提及的 4 人联机 PVE、排行榜、每日任务、赛季代码未实装（本地每日任务 / 本地战绩榜已做，云端排行未做）。
- **符文**：镶嵌骨架与面板操作已落地，部分规则与正式条目仍在迭代。
- **素材**：怪物行走帧、子弹、经验球、粒子贴图仍以立绘 + 缩放旋转 + 程序化圆形贴图表现；部分 UI 底板未做九宫格切分，整图拉伸在高分屏下边缘可能略糊。
- **屏幕外怪物剔除**：只做了标记位，实际剔除逻辑在 `BattleWorld.cleanup()` 未启用。
- 详细遗留与后续路线见 `docs/开发记录.md`、`docs/后期方向展望.md`。

## 九、配套文档索引

| 文档 | 内容 |
|---|---|
| `docs/开发记录.md` | 分阶段开发历程、关键缺陷修复、质量验证与版本演进 |
| `docs/后期方向展望.md` | P0/P1/P2 升级清单、版本里程碑与暂缓项 |
| `docs/AI开发对话总结.md` | AI 协作开发过程、决策记录、踩坑与可复用经验 |
| `docs/ui-audit/UI审计台账.md` | vc15/1.2.6 真机 14 屏修复前后对照 |
| `docs/ui-audit/UI复测记录-vc16-待续.md` | vc16 复测问题定位、坐标映射与配置白名单约束 |

## 十、开源协议

- LibGDX：Apache 2.0　|　KryoNet（预留）：BSD　|　Gson：Apache 2.0
- 美术、音效、文案为原创或 CC0 可商用素材；项目内保留声明。
