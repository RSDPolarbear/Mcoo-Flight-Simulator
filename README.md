# Mcoo Flight Simulator

Minecraft **26.2 / Fabric** 模拟飞行相关模组。

当前客户端版本：**26.2.12**

本仓库默认分支是 **客户端**。服务端伴生模组放在独立分支：

```text
server 分支 -> 服务端源码与历史版本
```

## 仓库结构（main / 客户端）

```text
client/
  source/      客户端源码
  releases/    客户端历史发布版本
```

服务端请切换到 `server` 分支。

## 客户端

- 模组名：Mcoo Flight Simulator
- 环境：Minecraft 26.2 / Fabric，客户端
- 功能：
  - Airbus 高度呼号
  - FlightAssistant 飞行辅助整合
  - Do a Barrel Roll 滚筒设置
  - HUD 透明度、机场距离、ILS 提示
  - 简单面板 / 硬核面板两套 UI

简单面板可选使用 [HiOre](https://github.com/GeminiAlpha-1/HiOre) 26.46.56+：

- 安装 HiOre → 新版简单面板
- 未安装 → 回退旧简单面板
- 硬核面板不依赖 HiOre

## 历史版本

客户端历史 jar：

```text
client/releases/<version>/
```

每个版本都带 `manifest.json`，记录版本、文件名、大小和 SHA-256。  
历史 commit 按时间从远到近排列，并带 `client-*` tag。

## 服务端

服务端是独立的 Fabric 伴生模组，用于向安装客户端模组的玩家下发导航数据和可选地形。

```text
git switch server
```

服务端结构：

```text
server/
  source/
  releases/
```

## 构建

客户端：

```text
cd client/source
gradle build
```

服务端：

```text
git switch server
cd server/source
gradle build
```

客户端简单面板需要把 HiOre 官方 Release 放到：

```text
client/source/libs/hiore-26.46.56+26.2.jar
```

`libs/`、`build/`、`dist/` 不提交。

## 许可

客户端源码使用 MIT License，见 `LICENSE`。

HiOre 是独立 LGPL-3.0-only 前置，不并入客户端 jar。

FlightAssistant、Do a Barrel Roll 等第三方组件见 `NOTICE.md`。
