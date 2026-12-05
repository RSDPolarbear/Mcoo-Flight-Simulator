# NOTICE / 第三方声明

本模组（鞘翅模拟飞行）以**嵌套 jar**（Jar-in-Jar）的方式打包了以下两个模组的
未修改二进制，用于做到「一个 jar 即装即用」。它们各自的许可证如下。

## 1. Airbus/Elytra Callouts 2.7.0（音频素材）

- 作者：mali
- 许可：MIT
- 项目页：https://modrinth.com/mod/airbus-callouts

本模组包含其无线电高度呼号音频（100 / 50 / 40 / 30 / 20 / 10 / 5）以及
失速（stall）、拉起（pull_up）采样，按原样复制，仅用于提供 Airbus 音色。
MIT 许可要求保留版权与许可声明。

## 2. FlightAssistant Continued 3.2.0（嵌套 jar）

- 作者：Henner4746（移植维护）、Octol1ttle（原作者）、mctaylors
- 许可：LGPL-3.0-only
- 项目页：https://modrinth.com/mod/flightassistant-continued
- 源码：https://github.com/Henner4746/FlightAssistant

以未修改的形式内置于 `META-INF/jars/flightassistant-3.2.0+mc26.2.jar`。
许可证全文见 `licenses/LGPL-3.0.txt`。

## 3. Do a Barrel Roll 3.8.4（嵌套 jar）

- 作者：enjarai
- 许可：GPL-3.0
- 源码：https://github.com/enjarai/do-a-barrel-roll

以未修改的形式内置于 `META-INF/jars/do_a_barrel_roll-3.8.4+26.2.jar`。
许可证全文见 `licenses/GPL-3.0.txt`。

> 说明：为了让本整合只保留「滚筒视角 + 灵敏度」，打包时修改了该嵌套 jar 的
> `fabric.mod.json`，移除了 `modmenu` 入口（隐藏 DaBR 原生设置页，避免暴露
> 推进/倾斜转弯/服务器选项）。其余代码未改动；这些功能在运行时由本模组强制关闭。
> 如需原始版本，请从上面的源码地址获取。

## 说明

本模组自身代码为 MIT（见 `LICENSE`）。由于打包了 GPL-3.0 的 Do a Barrel Roll，
如果你要**公开再分发**本整合 jar，需要整体遵守 GPL-3.0 并同时满足 LGPL-3.0 的要求
（提供对应源码、保留声明、允许替换库等）。个人自用不受影响。

本模组与上述项目的作者无隶属关系，也未获得其官方背书。

## 4. Panel switch click sound

- Source: Immersive Flight Simulator 2.1.2 jar, `assets/ifs/sounds/button2.ogg`
- Used at the user's request for the hardcore cockpit panel switch sound.
- The source jar does not include an explicit license file; confirm permission before public redistribution.

- ILS capture chime: Immersive Flight Simulator 2.1.2 jar, `assets/ifs/sounds/chime.ogg`
