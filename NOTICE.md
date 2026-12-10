# NOTICE — 许可声明

**Mcoo Flight Simulator Server（墨客小筑飞行模拟 · 服务端伴生模组）**
Copyright (C) 2026 McooServers / RSDPolarbear

本项目整体以 **GNU General Public License v3.0 only（GPL-3.0-only）** 发布。
许可证全文见仓库根目录的 `LICENSE`；随 jar 分发的是 `LICENSE_mcoo-flight-simulator-server`。

## 第三方组件

服务端不内嵌任何第三方模组；运行时依赖 Fabric Loader 与 Fabric API，
它们由用户自行安装，不属于本项目的分发物。

本模组通过 Fabric 自定义 payload 下发导航数据与可选地形，未安装客户端模组的
玩家不会被发送任何自定义包。
