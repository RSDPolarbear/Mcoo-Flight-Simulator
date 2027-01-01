# Mcoo Flight Simulator（墨客小筑飞行模拟）

Minecraft **26.2 / Fabric** 的客户端飞行模拟整合模组，附独立服务端伴生模组。

| 组件 | 当前版本 | 说明 |
|---|---|---|
| 客户端 | **26.19.10+mc26.2** | 默认 `main` 分支（已构建，未发布；最新发行版仍为 `client-26.19.9`） |
| 服务端 | **26.2.13+mc26.2** | 独立 `server` 分支 |

**最新发行版**：[`client-26.19.9`](https://github.com/RSDPolarbear/Mcoo-Flight-Simulator/releases/tag/client-26.19.9)
（资产 `mcoo-flight-simulator-26.19.9+mc26.2.jar`，源码随 tag 公开；上一版 `client-26.19.6`）。

**新手先读**：[`client/docs/用户手册.md`](client/source/docs/用户手册.md)
——安装、按键、两个面板、HUD、飞行计划、自动驾驶、盲降、与飞机模组联动，以及按现象查的排查手册。
也可以直接看配图 PDF：[`用户手册-26.19.10.pdf`](client/source/docs/用户手册-26.19.10.pdf)（33 页）。

客户端把 Airbus 高度呼号、FlightAssistant 飞行辅助、HUD、ILS 提示与简单 / 硬核两套面板
收进同一个 jar。FlightAssistant 自 26.9.0 起以 **fork 形式扁平并入**，不再是嵌套 jar；
自 26.10.0 起，安装 [Fly Me to the Mcoo](https://github.com/McooServers/Fly-Me-to-the-Mcoo)
并骑乘其载具时，HUD 自动改用飞机遥测（姿态 / 速度 / 高度 / 航向 / 坡度），下机回退基础仪表。
26.12.0 起接入 FMTM 26.37.69 / API 1.2：载具状态 HUD 接管、只关数值面板、AP/AT 经
`VehicleInputSink` 接管、载具告警与 AGL 呼号；鞘翅 / 步行只保留基础 HUD。
26.12.1 补完该版本验证并修复 ILS 地面可接通、自动油门饱和误触发复飞、包线上限告警不触发。
26.12.2 修复硬核面板新增模块的名称、自动驾驶俯仰摇晃与盲降决断高度断开时的推力保持。
26.12.3 修复硬核面板模块溢出、自动驾驶目标高度遮挡、鞘翅时长显示，并移除四个手动推力键。
26.13.0 在硬核面板 `FLIGHT PLAN` 卡新增可拖动的 110×110 迷你航图（左侧 5 个按钮相应缩短），
默认按当前计划自适应；纯客户端功能，服务端与协议未变。
26.13.1 把自动油门改为分阶段：正常飞行只保持推力（新增「巡航%」），只有进近段保持最后航点的
速度，不再用统一空速限制不同飞机；并修复末段进近判定与推力大起大落。
26.14.0 简化航点/进近数据模型：导航点只留位置 + 高度（删除 `speed`），机场新增进近速度
`approachSpeed`，每个跑道端可绑定进近导航点 `approachNavaid`；航图选落地机场时按玩家位置自动
补近端进近点，进近速度与 ILS 外/内点速度改取机场值。旧 navdata 保持兼容，服务端与协议未变。
26.14.1 修下降推力：面板「下降%」默认 60，下降段低于失速裕度时自动补推力，避免快速喷气机在
下降段速度掉到失速以下坠地；正常下降仍按设定推力，APPROACH / LANDING / 阶段机不变。
26.14.2 把航图自动补进近点的「近端」改为按航线判断：以落地机场前最后手动选择的导航点为准
（没有导航点时用起飞机场，再无才用第一端），不再受玩家当前位置影响。
26.14.3 在硬核面板左上角加了与简单面板相同的 HiOre 汉堡菜单入口，并兼容飞机模组的自由视角：
按住其自由视角键（默认左 Alt）可以转视角且不会断开自动驾驶，松开回到正常。
26.15.0 只认飞行载具：按飞机模组公开的 `flightProfile()` 区分飞行 / 地面载具（地面载具不进入
完全数据 HUD，平台以后改地面载具不需要我们跟着改）；并新增可重绑的「切换 HUD 显示」快捷键
（默认 `H`），简单 / 硬核两个面板的按键区都能看到和改绑。
26.15.1 整理硬核面板的 KEY BIND 卡：盲降与 FA 总开关换位、顺序固定，卡片高度按行数自适应，
不再在最后一行下面留大片空白。
26.15.2 修复从其他 HiOre 模组切换器进入本面板后按 ESC 先出现空白界面、再按一次才退出的问题：
关闭面板直接回到游戏（不再返回已卸载的上一个模组界面）；硬核面板汉堡入口仍回到硬核面板。
26.15.3 修复进近速度保持时推力在 0 和 100% 之间反复横跳：进近速度环改为推力空间平滑闭环
（按飞机模组公开的 `engineSpeed` 归一化、限制引擎目标变化速度），HUD 推力改为平滑变化。
26.15.4 自动油门和自动驾驶只能在地面以外接通：FA 核心 setter 要求驾驶飞行载具且已离地，
硬核面板在地面点击对应开关会提示「离地后才能接通…」并保持关闭；断开始终允许，落地不强制断开。
26.16.0 多跑道 / 斜向跑道：一个机场支持 0..N 条跑道（每条 2 端、任意 0..359° 航向），跑道与端
有稳定 ID、机场 `x/z` 改为机场参考点；航图绘制全部跑道线与进近参考点，新增「选择落地端」把
显式落地端写进计划，自动补点遍历全部端；盲降按显式端 → 最后进近点绑定 → 实时评分选端，
提示与日志带机场 / 跑道 / 端名，斜向几何、下滑道固定 3°、DH 取所选跑道；EFB 机场页可翻看
多条跑道；导航点编辑器支持多跑道并重新打包（保存只写 `runways`，旧文件兼容并迁移）。
26.17.0 升级到 HiOre 2.0（26.74.100+26.2）：简单面板与 FlightAssistant 设置改用 Vue 3 AOT +
Modern 主题（历史），接入 HiOre 模组中心（中文两行简介 + 点击入口）；硬核面板迁移到 HiOre 2.0 并保留
640×360 原飞机电门风格；纯客户端，服务端仍 26.2.13。
26.18.0 UI 精修：标签栏改 Vue 按钮（悬停 / 选中同高）、现代卡片布局；删除独立 FlightAssistant
设置页，7 个 FA 子标签并入简单面板「飞行辅助」，主开关放「通用」；硬核面板「FlightAssistant 设置」
与旧设置入口统一深链到「飞行辅助 > 通用」；硬核面板自定义文字按度量垂直居中、小航图按内容区下移。
画布仍为 512×288 / 640×360，纯客户端，服务端仍 26.2.13。
26.18.1 修复硬核面板两个实测问题：小航图改用控件布局后的 bounds 绘制，修复整体上移 26 设计像素及
滚动不跟随；`DISPLAYS` 卡加宽到 310 与 CALL OUTS 列对齐，5 字模块标签完整显示。
26.18.2 把 DISPLAYS / COMPUTERS 模块电门文字缩到 90%，让完整显示后的 5 字标签与电门边框留出间距。
26.19.0 将简单面板整体重做为现代设置页：左侧栏（品牌 / 四个主区 / 底部硬核面板与模组中心）+ 右侧主区
（标题、完成按钮、下划线 FA 子标签、圆角卡片）、深海军蓝 + 玫瑰粉自定义 SOFT 主题、HD 字体与不透明背景；
设计画布仍 512×288 但改用 `FitPolicy.CONTAIN` 随窗口整体缩放；硬核面板保持 640×360 电门风格，
服务端 26.2.13 不变。
26.19.1 按实测反馈修正简单面板：强调色改为飞行 HUD 同款绿色并统一按钮 / 选区和焦点状态；
行内控件加右侧留白、开关收回卡片；修复从模组中心返回后条件内容空白的 AOT 重入问题；
「≡ 切换模组」入口位于「模组中心」上方，硬核面板移到右上角并取消「完成」按钮（Esc 关闭）；
硬核面板与配置格式不变。
26.19.2 收紧简单面板主题 TypeStyle 的行高 / 回退度量并去掉「切换模组」前的三条杠（后续 26.19.3
实测确认 HiOre HD 字体按 TypeRole 固定逻辑字号，TypeStyle.fontSize 不改 HD 字形）。
26.19.3 将简单面板侧栏的品牌副标题与版本合并为一行，并通过 Java slot 缩放控件在 96 设计像素
侧栏内完整显示 `FLIGHT SIMULATOR v26.19.3+mc26.2`（含 `+mc26.2`）；硬核面板与配置格式不变。
26.19.4 把整个简单面板（文字、控件、卡片、弹层和模组切换抽屉）缩为原来的 50% 并居中显示，
深海军蓝背景仍铺满窗口；外层仍为 512×288 设计画布与 `FitPolicy.CONTAIN`，硬核面板保持 640×360、
模组中心与配置格式不变。
26.19.5 把简单面板整体缩放调整为 75% 并居中（可视 384×216 设计像素），同时移除整窗深色填充与
内层 `PANEL` 根背景，背景透明、透出实时游戏内容（标题界面为全景）；侧栏与卡片保留深色底板，
硬核面板仍 640×360，模组中心与配置格式不变。
26.19.6 修正简单面板背景范围：保留深海军蓝菜单背景，但只覆盖缩放后的面板内容（内层恢复默认
`PANEL` 根），面板以外透明，标题界面外围显示全景、存档内面板外围透出实时游戏 / HUD；75% 缩放、
硬核面板 640×360、模组中心与配置格式不变。
26.19.7 将 Fabric / PCL / ModMenu 读取的模组图标换成新的 Mcoo Flight Simulator 标志（同套
128×128 图标成品替换 `assets/elytra_flight_simulator/icon.png`）；无代码逻辑、布局、依赖或协议变化。
26.19.8 将 HiOre 跨模组切换抽屉中本模组条目的三横线图标换成当前模组 logo，使用公开的
`HiOreScreenRegistry.Entry.textureIconId` 复用 `elytra_flight_simulator:icon.png`；简单面板与硬核
面板的切换抽屉同步生效，无布局 / 依赖 / 协议变化。
26.19.9 按反馈把模组图标换成同标志的白色透明底版本：由 `mcoo-flight-simulator-white.svg`
栅格化 128×128 透明 PNG 替换 `assets/elytra_flight_simulator/icon.png`，Mod Menu / PCL 与 HiOre
切换抽屉都显示白色 logo；无代码逻辑、布局、依赖或协议变化。
26.19.10 修复打开 / 切换模组 UI 时闪一帧黑背景：Minecraft 26.2 的 `setScreenAndShow` 强制帧
会跳过世界渲染，透明面板露出黑底；客户端自有界面统一改用 `Gui.setScreen`（`ScreenSwitch`），下一个正常帧
同时渲染世界与界面。覆盖简单 / 硬核面板、EFB、飞行计划与跨模组切换；无布局 / 协议 / 服务端变化。
服务端是可选伴生模组，向安装客户端的玩家下发导航数据与可选地形。

## 必要前置

### 客户端

| 前置 | 版本要求 | 是否必需 |
|---|---|---|
| Minecraft | 26.2 | 必需 |
| Fabric Loader | ≥ 0.19.2（实测 0.19.3） | 必需 |
| Fabric API | 0.160.0+26.2 | 必需 |
| Java | 25 | 必需 |
| [HiOre](https://github.com/McooServers/HiOre) | ≥ 26.74.100（HiOre 2.0） | **必需**，独立前置，不内嵌 |
| YACL | 3.9.6+26.2 | 必需（FlightAssistant 依赖） |
| Architectury | 21.0.3 | 必需（FlightAssistant 依赖） |
| Fabric Language Kotlin | 1.13.13+kotlin.2.4.10 | 必需（FlightAssistant 依赖） |
| ModMenu | 20.0.2 | 可选 |
| [Fly Me to the Mcoo](https://github.com/McooServers/Fly-Me-to-the-Mcoo) | ≥ 26.37.69+26.2 | 可选软依赖；完全数据 HUD / 载具控制需要 API 1.2。同时安装时 Fabric API 需 ≥ 0.161.0+26.2 |

FlightAssistant 已 fork 并合并进客户端 jar，**不要再单独安装**。
Do a Barrel Roll **不再内嵌**：想要桶滚 / 滚筒视角的玩家可以单独安装，与本模组互不依赖。

### 服务端

| 前置 | 版本要求 |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | ≥ 0.19.3 |
| Fabric API | 0.160.0+26.2 |
| Java | 25 |

服务端不需要 HiOre。

## 安装

1. 把 `mcoo-flight-simulator-26.19.10+mc26.2.jar` 和 `hiore2.0-26.74.100+26.2.jar` 放进 `mods/`。
2. 删除同 mod id 的旧版本（`mods/` 中不要留两个 `elytra_flight_simulator`）。
3. 需要 Fabric API、YACL、Architectury、Fabric Language Kotlin；ModMenu 可选。
4. 可选：安装 Fly Me to the Mcoo ≥ `26.37.69+26.2`（客户端 + 服务端），骑乘其载具即可
   自动启用完全数据 HUD / 载具 AP/AT；旧版或不装则使用基础仪表。
5. 服务端（可选）：把 `mcoo-flight-simulator-server-26.2.13+mc26.2.jar` 放进服务端 `mods/`。

详细功能与配置见 [`client/README.md`](client/README.md)，服务端见 [`server/README.md`](server/README.md)。

## 构建

```powershell
cd client
gradle build
```

客户端构建需要：

```text
client/libs/hiore2.0-26.74.100+26.2.jar
client/libs/hiore-maven/                       # 构建期 Vue AOT 插件（不进入发布 jar）
client/libs/yet_another_config_lib_v3-3.9.6+26.2-fabric.jar
client/libs/flymetothemcoo-api-26.37.69+26.2.jar
client/vendor/flightassistant/artifact/flightassistant-fabric-3.2.0+mc26.2.jar
```

FlightAssistant fork 的完整源码在 `client/vendor/flightassistant/`，改动说明与重建步骤见
同目录 `FORK.md`。

## 许可

- 本项目（客户端与服务端）：**GPL-3.0-only**，见 `LICENSE`。
- 合并的 FlightAssistant Continued 3.2.0 fork：**LGPL-3.0-only**，源码随项目提供。
- Airbus 呼号音频：MIT（mali）。
- HiOre：LGPL-3.0-only，外部前置，不内嵌。
- Fly Me to the Mcoo：GPL-3.0-only，外部软依赖；本项目只编译期引用其公开 API 构件，不内嵌实现。

再分发时按 GPL-3.0 提供对应源码、按 LGPL-3.0 提供 fork 源码并保留第三方声明；
详见 [`NOTICE.md`](NOTICE.md)。
