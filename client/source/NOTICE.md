# NOTICE — 许可与第三方声明

**Mcoo Flight Simulator（墨客小筑飞行模拟）**
Copyright (C) 2026 McooServers / RSDPolarbear

本项目整体以 **GNU General Public License v3.0 only（GPL-3.0-only）** 发布。
许可证全文见仓库根目录的 `LICENSE`；随 jar 分发的是 `licenses/GPL-3.0.txt`。

本模组内嵌了下列组件，让用户装一个 jar 即用。它们不是本项目的代码，
各自保留原许可与署名（FlightAssistant 为本项目维护的 fork，见下）。

---

## 1. Airbus/Elytra Callouts 2.7.0 — 音频素材

- 作者：mali
- 许可：MIT
- 项目页：https://modrinth.com/mod/airbus-callouts

包含无线电高度呼号（100 / 50 / 40 / 30 / 20 / 10 / 5）与失速、拉起采样，
按原样复制，仅用于提供 Airbus 音色。MIT 要求保留版权与许可声明，此处保留。

## 2. FlightAssistant Continued 3.2.0 — fork（LGPL-3.0-only，已修改）

- 作者：Henner4746（移植维护）、Octol1ttle（原作者）、mctaylors
- 许可：LGPL-3.0-only
- 上游：https://github.com/Henner4746/FlightAssistant
  提交 `2de6419cf76e2bcf28c3ee726344d54d157b862a`，tag `v3.2.0`
- 源码：`client/vendor/flightassistant/`，改动说明见同目录 `FORK.md`
- 自 26.9.0 起不再以嵌套 jar 打包：类、资源与 mixin 配置合并进本模组单 jar；
  构建用副本位于 `client/vendor/flightassistant/artifact/`

本地改动摘要：

- 裁剪为只构建 `26.2-fabric`；
- 修复 Gradle 9.9 下 Stonecutter 预处理源码未接入 source set 的问题；
- HUD 开关不再按滑翔 / 鞘翅状态门控，新增 basic profile（航向 / 速度 / 高度 /
  垂直速度 + 告警）；
- 新增 `FAMcooMode` 数据模式开关与遥测注入点（`FAMcooVehicleState` /
  `FAMcooVehicleTelemetry`），完全数据模式下大气数据与 HUD 数据改读飞机遥测，
  俯仰梯度 / 航向刻度以飞机姿态为基准；数据由主工程通过 Fly Me to the Mcoo 公开 API 提供。

许可证全文见 `licenses/LGPL-3.0.txt`。LGPL 要求允许替换该库：本项目公开 fork
源码，用自行编译的 `flightassistant-fabric-3.2.0+mc26.2.jar` 覆盖 `artifact/`
后重新构建主工程即可，无需改动本模组代码。

## 3. HiOre — 外部前置（不内嵌）

- 许可：LGPL-3.0-only
- 独立安装，最低 26.74.100（HiOre 2.0），本项目只调用其公开 API。
- 构建期使用 HiOre 2.0 的 `dev.hiore.vue` 26.74.100+26.2 Gradle 插件（LGPL-3.0-only，
  位于 `client/libs/hiore-maven/`）；插件只在构建机运行，**不进入发布 jar**。
- Vue AOT 只生成调用 HiOre 公开 API 的 Java 场景代码；发布物不含 Vue/JS 运行时。
- 本项目不打包、不反编译 HiOre。

## 4. Fly Me to the Mcoo — 外部软依赖（不内嵌）

- 作者：McooServers；许可：GPL-3.0-only
- 项目：https://github.com/McooServers/Fly-Me-to-the-Mcoo
- 本项目只在编译期引用其公开 API 构件 `flymetothemcoo-api`（API 1.2，`compileOnly`），
  运行时由 FMTM 主 Mod 通过 Jar-in-Jar 提供；**不打包、不内嵌、不反编译**其任何实现代码。
- 最低软依赖版本 `26.37.69+26.2`；未安装 / 旧版 FMTM 时本模组功能不受影响（HUD 使用基础数据）。

## 关于 Do a Barrel Roll

本模组**不再内嵌** Do a Barrel Roll。之前版本内置过裁剪版，用于视角滚转与倾斜转弯；
现在这两项已不由本模组提供：

- 视角滚转（画面随坡度倾斜）由飞机模组自己实现；
- 想要桶滚 / 滚筒视角的玩家，可以**单独安装 Do a Barrel Roll**（GPL-3.0，
  https://github.com/enjarai/do-a-barrel-roll）。本模组不依赖它、不读取它的配置，
  两者同时安装互不影响。

---

## 整体说明

- 本项目自研代码与资源按 GPL-3.0-only 发布：可自由使用、修改、再分发，
  但再分发时须同样以 GPL-3.0 提供对应源码，并保留本文件中的第三方声明。
- 内嵌的 LGPL 组件（FlightAssistant fork）仍受 LGPL-3.0 约束：保留声明、
  附许可证全文、提供对应源码并允许替换。
- 本项目与上述项目作者无隶属关系，也未获得其官方背书。
