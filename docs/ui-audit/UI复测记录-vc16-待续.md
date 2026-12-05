# 《重生之满级暴击》vc16 UI 复测记录（待续，交接用）

> 本记录由中断前的复测流程落盘，供后续接手（人 / AI）继续开发。
> 进度口径：进度 = 该界面复测完成度；作用占比 = 该界面在整套 UI 复测中的权重，合计 100%。
> 产物标注要求（用户明确要求）：每个截图 / 产物都要标注**生成时间、对应进度、真实作用占比**。

## 一、项目基线

| 项 | 内容 |
|---|---|
| 工程路径 | `E:\new-address\17重生之满级暴击` |
| 包名 | `com.yunluhezi.maxcrit`；市场编号 3 |
| 当前版本 | versionCode 16 / versionName 1.2.7（vc16，已五源投递归档） |
| 技术栈 | LibGDX，SpriteBatch + 位图字体；UI 设计分辨率固定 **1280×720**（`BaseScreen.uiVp`，FitViewport） |
| 源码根 | `core\src\main\java\com\yunluhezi\maxcrit\` |
| 本轮任务 | 模拟器逐屏复测 vc16 现有版本 UI：先抓每屏真实基线截图 → 列实测问题与解决方法 → 验证后再出修复后真实截图；每个产物标注时间 / 进度 / 占比 |
| 历史台账 | `docs\ui-audit\UI审计台账.md`（vc15/1.2.6 修复前后对照，before/ after/ 目录） |

### 工具链（LC 本机，Windows）

- SDK：`D:\Android\Sdk`；adb：`D:\Android\Sdk\platform-tools\adb.exe`
- Gradle：`E:\tool\gradle-8.9\bin\gradle.bat`（工程无 gradlew）；构建一律 `--no-daemon`；先 `:core:compileJava` 回归，再 `:android:assembleRelease`
- apksigner：`D:\TOOL\Android\Sdk\build-tools\35.0.0\apksigner.bat`
- 模拟器 AVD：`yunlu_api34`，端口 `5554`（Android 14 / API34，swiftshader 软件渲染）。**本轮已停止：emulator/qemu 进程已全部退出，adb 列表中无 5554。**
- 设备复核（2026-12-05）：
  - `A2LV6R1A11001684`（NTN_AN20，横屏 2376×1080）为真机。
  - `127.0.0.1:7555` **经进程端口核对实为 MuMu 模拟器实例**（监听进程 PID 46976 = `MuMuNxDevice.exe`，实例 MuMuPlayer-15.0-1；系统镜像伪装成 vivo V2245A / PD2245 / Android 15，`ro.kernel.qemu` 未置位，勿被 getprop 机型信息误导）。该实例 MuMuNxMain 启动参数携带另一工程 `E:\new-address\19个人信息\base-triage\base.apk`，**非本轮复测设备，未操作、未强杀**；如需彻底停用模拟器，需另行关闭 MuMu 实例及其后台服务（MuMuNxService/MuMuNxMain/MuMuNxDevice/MuMuRemote*）。

### 坐标映射（设计 1280×720 → 模拟器帧 2340×1080）

FitViewport：scale = min(2340/1280, 1080/720) = **1.5**；水平黑边 ox = (2340−1920)/2 = **210**；垂直满高。

- 设备 X = 210 + 1.5 × 设计 X
- 设备 Y = 1080 − 1.5 × 设计 Y（截图 Y 向下，LibGDX Y 向上）

> 自绘 GL/Canvas 界面，`uiautomator dump` 抓不到游戏内控件；只能按源码按钮矩形 + 上述映射点击后截图观察。

## 二、已抓基线截图（目录 `before2_vc16\`，vc16 现状）

| 编号 | 界面 | 基线文件（时间戳） | 复测结论 | 遗留问题 |
|---|---|---|---|---|
| 21 | 启动警告页 | `21_warning_20261205-190615.png` | 标题 / 正文完整，无缺字叠行、无黄底 | **P1** 按钮文字超描边框 |
| 22 | 菜单公告弹窗 | `22_notice_20261205-190849.png` | 正文 4 行完整，与按钮分离 | **P2** 按钮文字两端略超框 |
| 23 | 裸菜单主页 | `23_menu_bare_20261205-190743.png` | 顶部导航 chip 与横幅分层；四入口图标+文字分离 | **P3** 左上数据徽章标签与数值贴边 |
| 24 | 角色选择页 | `24_role_20261205-190743.png` | 三卡三行分离，名字完整 | **P5** 属性行 × 与数字间距偏紧 |
| 25 | 图鉴收集页 | `25_collection_20261205-190849.png` | 6 行三列分离，计数与配置一致（神装18/成就8/角色3/关卡4/怪物16/技能44） | 无阻断问题 |
| 26 | 商店页 | `26_shop_20261205-190917.png` | 7 件商品三列分离，末行不压返回 | **P6** 首件描述末尾近右缘 |
| 27 | 神装背包页 | `27_bag_20261205-190941.png` | 左列行距均匀，选中项高亮正常，未选中无悬浮按钮 | **P7** 滚动提示首字贴边；**P8** 套装面板与符文入口重叠 |
| 28 | 战斗 HUD | `28_hud_20261205-190442.png` | 波次 / 血条 / 暴击面板 / 左下属性分区可见，不叠字 | 需战斗中二次复核（本轮模拟器战斗场景曾崩溃掉线一次） |
| 32 | 设置弹窗 | `32_settings_20261205-190701.png` | 检查更新 / 音量 / 画质 / 灵敏度分行 | **P4** 音量标签与百分比贴边 |

> 目录内 `probe_*.png` 与同编号时间戳较早的重复图为过程产物，正式基线以上表为准；删除需用户确认，未擅自清理。

## 三、已识别问题清单（含定位与建议修复）

严重度：🔴 视觉重叠 / 溢出阻断；🟠 贴边 / 间距偏紧，可读不阻断；🟡 轻微观感。

### P1 🔴 警告页按钮文字超出描边框（历史遗留 #1 仍在）
- 现象：底部「我已知晓，进入游戏」金色文字左右两端跑出紫色描边框，框只包住中段。
- 定位：`screen\WarningScreen.java:34` `btnOk = Rectangle(440,138,400,80)`；按钮渲染走 `ui\UiKit.java` `button()`（`UiKit.FS_BIG=1.6`）。9 个字符在宽 400 框内超宽。
- 建议修复（二选一，优先加宽框保字号）：
  1. 按钮框加宽并居中：宽 400→520，x 440→380；或
  2. 按钮文字字号降到 `FS_BODY(1.1)`。
- 复核：其它用长文案的主按钮是否同病。

### P2 🟠 公告「知道了」按钮文字两端略超框（P1 同类，历史遗留 #1）
- 定位：`ui\NoticeDialog.java:35` `bw=260, bh=60`；`UiKit.button` FS_BIG=1.6。
- 建议：bw 260→300 居中，或按钮文字字号降到 1.4。

### P3 🟠 菜单左上数据徽章标签与数值贴边
- 现象：「回溯印记 15」数值紧贴「记」字右缘，贴近面板右缘；三行同构。
- 定位：`screen\MenuScreen.java` `renderDataBadge()` 168–186 行：标签 x=50 宽 120 左对齐，数值 x+130。
- 建议：数值区改为右对齐到面板右缘（面板 x30 宽280 → 右缘 310），标签与数值之间留固定间距；复核三行对齐。

### P4 🟠 设置 / 暂停音量标签与百分比贴边（历史遗留 #2 仍在）
- 现象：「音乐音量60%」「音效音量100%」标签与百分紧贴，「1」贴「音」字；与 − 按钮间距偏紧。
- 定位：`ui\SettingsDialog.java` `drawVolumeRow()` 165–177：label `X+50` 宽150 左对齐；百分比 `minus.x−100` 宽90 居中。`ui\PauseMenuDialog.java` 同构，需一并复核。
- 建议：标签与百分比之间留固定间距；百分比改右对齐、贴到 − 按钮左侧；标签字号复核（历史 vc15 曾从 1.3 降到 1.0）。

### P5 🟡 角色 / 属性行乘号与数字间距偏紧
- 现象：「生命 ×1.0 攻击 ×1.1」中 × 与数字贴得较紧。
- 定位：`screen\RoleScreen.java` 属性行渲染；字体基准字符间距所致。
- 建议：数值前加半角空格，或在该串渲染时微调字距；非阻断，可随 P1/P4 同批处理。

### P6 🟡 商店首件描述末尾近右缘
- 现象：「追猎套武器：攻击与移速向」末尾「向」字贴近描述列右缘。
- 定位：`screen\ShopScreen.java` 描述列宽度 / 文案。
- 建议：缩短该条文案，或放宽描述列；复核其余商品描述换行。

### P7 🟠 背包滚动提示首字贴左（历史遗留 #3 仍在）
- 现象：左列底部「滑动查看更多」首字被切 / 贴左边缘（截图见「动查看更多」）。
- 定位：`screen\BagScreen.java` `renderLeftList()` 156 行，提示 `x=52`；需核对列表裁剪区左缘与文字起点。
- 建议：提示文字内缩到面板内安全边距，或文案改「上滑查看更多」并确认不超左缘；确认未被裁剪。

### P8 🔴 背包右下套装效果面板与「符文」入口重叠（本轮新发现，视觉重叠）
- 现象：右下「套装效果 (2/4/6)」面板压住右下角「符文」按钮文字，「符文」二字一半叠在套装面板上。
- 定位：`screen\BagScreen.java`
  - 套装面板 `renderSetPanel()` 241–252：`panel(796,30,256,96)`（右缘 1052，纵向 y30–126）
  - 符文按钮 `btnRune = Rectangle(1100,30,120,52)`（纵向 y30–82，与面板纵向重叠）
- 建议修复：把套装面板缩窄 / 上移，符文按钮下移或右移，二者**垂直分家**不再重叠；修复后在真机 / 模拟器实测右下角两块控件边界不相交。

## 四、本轮尚未复测的屏（接手后优先补抓基线）

| 编号 | 界面 | 对应源码 | 备注 |
|---|---|---|---|
| 29 | 暂停面板 | `ui\PauseMenuDialog.java`（`GameScreen` 返回键弹出） | 复核 P4 同类音量行；历史 vc15 已修过一次 |
| 30 | 觉醒天赋页 | `screen\TalentScreen.java` | 复核 12 卡三行分离、长描述单行、第四行状态完整 |
| 31 | 成就录页 | `screen\AchievementScreen.java` | 复核 8 条三列分离、汇总区清晰 |
| 33 | 技能三选一 | `ui\SkillChoiceDialog.java` | 复核标题居中、描述两行内、流派行分离；两条超武长文案（sk_reb_2 死亡凝视、sk_void_1_ex 虚空主宰）上轮未真机刷到，需实测 |
| 34 | 结算弹窗 | `ui\ResultDialog.java` | 复核图标不压标题、6 行数据分离、末行不压底部按钮 |
| — | 任务 / 排行页 | `screen\DailyRankScreen.java` | 菜单「任务」入口，顺带复测 |

## 五、关键源码索引

- 公共组件 / 字号 / 配色：`ui\UiKit.java`（`FS_TITLE/HEADER/BIG/BODY/SMALL`；`panel/panelSolid/button/chip/drawLabel/text/textWrap`）
- 启动流：`screen\WarningScreen.java` → `GameLogoScreen` → `LoadingScreen` → `MenuScreen`
- 菜单：`screen\MenuScreen.java`（含 `NoticeDialog` 收尾公告、`SettingsDialog`、`UpdateDialog`）
- 子屏：`RoleScreen / CollectionScreen / ShopScreen / BagScreen / TalentScreen / AchievementScreen / TowerScreen / DailyRankScreen`
- 弹窗 / HUD：`ui\NoticeDialog / SettingsDialog / PauseMenuDialog / ResultDialog / SkillChoiceDialog / Hud`
- 配置计数基线（vc16）：skill 44 / equip 18 / monster 16 / talent 12 / achievement 8 / unlock 18

## 六、观察到的非 UI 待复核项（不阻塞本轮 UI 修复，记录在案）

1. **应用内更新下载极慢**：59 主源实测前 5 MB 耗时 134.7 s、约 **36 KB/s**；下载实现 `update\UpdateChecker.java` `downloadTo()` 为单线程 `HttpURLConnection`、64 KB 缓冲，无分段 / 多线程 / 断点续传。42.5 MB 全包估算约 20 分钟。
2. **同版本仍弹更新**：模拟器本机即 vc16/1.2.7（code 16），与远端清单 code 16 相等，按 `check()` 逻辑 `info.versionCode > cur` 不应触发 NOTICE；实测仍进入下载态。需复核 `AndroidUpdateBridge.getInstalledVersionCode()` 读取、清单缓存或回退源版本号。
3. **模拟器稳定性**：swiftshader 软件渲染在进入战斗场景后曾崩溃掉线一次；复测战斗 / HUD / 技能三选一 / 结算时留意设备连接，掉线后重启 AVD 即可。

## 七、接手后流程与验收要求

1. 补抓第四节未复测屏基线截图（标注生成时间 / 进度 / 占比）。
2. 按第三节 P1–P8 定位改布局 / 字号 / 间距；只动 UI 层，不碰存档编解码、战斗数值与配置接入约束。
3. 回归：`:core:compileJava` 0 错误；无头自测 `core\...\LogicSelfTest.java` 全过（上轮 132 例）。
4. 装机复测：逐屏出修复后真实截图，与 before2_vc16 基线对照；更新本台账 / 历史台账。
5. 发版闭环（按工程惯例）：改动后升 versionCode/versionName → assembleRelease → apksigner 验签 → 59 主源投递 + GitHub/Gitee 归档镜像 → 兜底清单 / 官网两页同步 → 两仓推送；是否正式发版以后续指令为准。

### 配置接入硬约束（修复时勿破坏）
- 怪物 ai 仅 chase/strafe/charger；affix 白名单 swift/shield/split/resist/explode。
- 装备槽位 weapon/helmet/cape/amulet/boots/ring；套装 set_crack/set_void/set_dawn/set_stalker/set_ember。
- 属性基线 critRate 4~35、critDamage 10~120、attack 0~12、hp 0~50、moveSpeed 0~25；quality 2~5。
- 成就 / 解锁 metric 白名单：totalRuns、maxTowerFloor、biggestCrit、biggestDamage、echoMarks、unlockedEquips、talents、clearedStages；op `>=`/`>`/`==`。
