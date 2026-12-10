# NOTICE — 许可与第三方声明

**Mcoo Flight Simulator（墨客小筑飞行模拟）**
Copyright (C) 2026 McooServers / RSDPolarbear

本项目整体以 **GNU General Public License v3.0 only（GPL-3.0-only）** 发布。
许可证全文见仓库根目录的 `LICENSE`；随 jar 分发的是 `licenses/GPL-3.0.txt`。

本模组以嵌套 jar（Jar-in-Jar）的方式打包了下列组件，让用户装一个 jar 即用。
它们不是本项目的代码，各自保留原许可与署名。

---

## 1. Airbus/Elytra Callouts 2.7.0 — 音频素材

- 作者：mali
- 许可：MIT
- 项目页：https://modrinth.com/mod/airbus-callouts

包含无线电高度呼号（100 / 50 / 40 / 30 / 20 / 10 / 5）与失速、拉起采样，
按原样复制，仅用于提供 Airbus 音色。MIT 要求保留版权与许可声明，此处保留。

## 2. FlightAssistant Continued 3.2.0 — 嵌套 jar（未修改）

- 作者：Henner4746（移植维护）、Octol1ttle（原作者）、mctaylors
- 许可：LGPL-3.0-only
- 源码：https://github.com/Henner4746/FlightAssistant
- 位置：`META-INF/jars/flightassistant-3.2.0+mc26.2.jar`

以未修改的原样打包，许可证全文见 `licenses/LGPL-3.0.txt`。
LGPL 要求允许替换该库：本项目源码公开，把 `src/main/resources/META-INF/jars/`
下的同名 jar 换成自行编译的版本重新构建即可，无需改动本模组代码。

## 3. Do a Barrel Roll 3.8.4 — 嵌套 jar（已修改）

- 作者：enjarai
- 许可：GPL-3.0
- 源码：https://github.com/enjarai/do-a-barrel-roll
- 位置：`META-INF/jars/do_a_barrel_roll-3.8.4+26.2.jar`

**修改内容（唯一改动）**：删除 `fabric.mod.json` 的 `entrypoints.modmenu` 入口，
使 ModMenu 不再显示 DaBR 原生设置页，避免暴露推进 / 倾斜转弯 / 服务器选项。
其余文件与上游 3.8.4 一致，Java 代码未改；这些功能在运行时由本模组强制关闭。

GPL-3.0 要求分发修改版时提供对应源码。该修改的「源码」就是修改后的
`fabric.mod.json`，已随 jar 分发于 `licenses/do_a_barrel_roll-fabric.mod.json`；
复现脚本为 `licenses/patch_do_a_barrel_roll.py`，其余源码取上游同一版本。

## 4. 面板音效 — 待授权确认

- 来源：Immersive Flight Simulator 2.1.2 jar
  - `assets/ifs/sounds/button2.ogg` — 硬核面板开关音
  - `assets/ifs/sounds/chime.ogg` — ILS 截获提示音
- 该 jar 未附带明确许可文件。**公开再分发前必须确认授权，或替换为自制音效。**
  在确认之前，请勿把本 jar 用于正式再分发。

## 5. HiOre — 外部前置（不内嵌）

- 许可：LGPL-3.0-only
- 独立安装，最低 26.52.60，本项目只调用其公开 API。
- 本项目不打包、不反编译 HiOre。

---

## 整体说明

- 本项目自研代码与资源按 GPL-3.0-only 发布：可自由使用、修改、再分发，
  但再分发时须同样以 GPL-3.0 提供对应源码，并保留本文件中的第三方声明。
- 内嵌的 LGPL 组件仍受 LGPL-3.0 约束（保留声明、附许可证全文、允许替换）。
- 本项目与上述项目作者无隶属关系，也未获得其官方背书。
