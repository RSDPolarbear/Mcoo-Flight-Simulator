# Mcoo Flight Simulator

Minecraft **26.2 / Fabric** 模拟飞行模组。

| 组件 | 当前版本 | 说明 |
|---|---|---|
| 客户端 | **26.4.0+mc26.2** | 默认 `main` 分支 |
| 服务端 | **26.2.12+mc26.2** | 独立 `server` 分支 |

客户端提供 Airbus 高度呼号、FlightAssistant 飞行辅助、Do a Barrel Roll 滚筒设置、HUD 信息、ILS 提示，以及简单/硬核两套面板。

服务端是独立的 Fabric 伴生模组，用于向安装了客户端的玩家下发统一导航数据和可选地形。

## 必要前置

### 客户端

| 前置 | 版本要求 | 是否必需 |
|---|---|---|
| Minecraft | 26.2 | 必需 |
| Fabric Loader | ≥ 0.19.3 | 必需 |
| Fabric API | 0.160.0+26.2 | 必需 |
| Java | 25 | 必需 |
| [HiOre](https://github.com/GeminiAlpha-1/HiOre) | ≥ 26.46.57 | **必需**，独立前置，不内嵌 |
| Mcoo-Lights-Addition | ≥ 26.8.0 | PAPI 客户端渲染需要；不装灯包时该功能无效果 |
| YACL | 3.9.6+26.2 | 必需（FlightAssistant 依赖） |
| Architectury | 21.0.3 | 必需（FlightAssistant 依赖） |
| Fabric Language Kotlin | 1.13.13+kotlin.2.4.10 | 必需（FlightAssistant / DaBR 依赖） |
| Cicada | 0.15.3+26.2 | 必需（DaBR 依赖） |
| ModMenu | 20.0.2 | 可选 |

FlightAssistant 和 Do a Barrel Roll 已打包进客户端 jar，**不要再单独安装**。

### 服务端

| 前置 | 版本要求 |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | ≥ 0.19.3 |
| Fabric API | 0.160.0+26.2 |
| Java | 25 |

服务端不需要 HiOre。

## 安装

### 客户端

1. 安装 Fabric Loader 0.19.3+ 和 Fabric API。
2. 把以下文件放入 `mods/`：

```text
Mcoo-Flight-Simulator-26.4.0+mc26.2.jar
hiore-26.46.57+26.2.jar
```

3. 安装 YACL、Architectury、Fabric Language Kotlin、Cicada。
4. 删除旧的 `airbus-callouts-*.jar`，不要重复安装 FlightAssistant / Do a Barrel Roll。
5. 可选安装 ModMenu。

### 服务端

1. 安装 Fabric Loader 0.19.3+ 和 Fabric API。
2. 把服务端 jar 放入 `mods/`：

```text
Mcoo-Flight-Simulator-Server-26.2.12+mc26.2.jar
```

3. 按需编辑：

```text
config/elytra_flight_simulator/navdata.json
```

服务端没有安装客户端模组的玩家不会收到自定义数据。

## 最新更新：26.4.0

### 客户端

- 适配 **Mcoo-Lights-Addition 26.8.0+** 的 PAPI 灯头契约
  - 灯头识别改为 `white_concrete` / `red_concrete`
  - scale 校验改为 `0.6 / 0.6 / 0.075`
  - 四灯头 localX 顺序与阈值保持不变
  - 旧版 `light[8]` / `cave_air` 灯头不再识别，会退回服务端近似逻辑
- PAPI 客户端渲染保持每帧 `blockRenderState()` 路径，默认开启
- **Mcoo-Lights-Addition 26.8.0+** 是 PAPI 功能的前置；不装灯包时该功能无效果
- 服务端保持 `26.2.12`，无需更新

### 26.3.13 主要内容

- 支持 **Mcoo-Lights-Addition** 的 PAPI 灯检测联动
- 客户端按本地玩家每帧计算 PAPI 红白，服务端状态只给未装模组玩家兜底
- 模组显示名改为 **Mcoo Flight Simulator**
- 硬核面板固定为 **640 × 360** 设计尺寸，界面尺寸变化时整体缩放
- 硬核面板背景改为半透明，卡片间和面板外可以透出游戏世界
- 修复硬核面板缩放后的鼠标点击、拖动、滚轮和裁剪区域
- 移除旧版简单面板，简单面板统一使用 HiOre
- HiOre 版本要求提升到 **26.46.57+**
- 简单面板使用 `SCENE_WIDE` 448 宽场景
- 修复简单面板标题栏、硬核按钮、FA 设置按钮、完成按钮的对齐
- 单个「高度呼号总开关」不再套两层容器
- 移除底部多余的「面板」标题

### Mcoo-Lights-Addition PAPI 联动

- 识别 Mcoo-Lights-Addition 数据包生成的 `block_display` PAPI 灯头
- 识别条件：`light[level=8]` / `cave_air`，scale 为 `1.6667 / 1 / 1.6667`
- 四灯头阈值：`6.2° / 4.6° / 1.4° / -0.2°`
- 玩家绕到灯背面时保持最后一次计算结果
- 不增加配置开关，默认启用
- 不需要更新服务端；未安装本模组的玩家仍使用数据包的最近玩家逻辑

### 服务端

- 本版无服务端代码改动
- 服务端保持 **26.2.12+mc26.2**
- 与客户端 **26.3.13** 兼容

## 版本规则

版本号格式：

```text
年份 . 功能累计 . 修复累计
```

例如：

```text
26.2.12 -> 26.3.13
```

只有换年份时才归零，功能和修复数字持续累加。

## 下载

正式发布在 GitHub Releases：

https://github.com/RSDPolarbear/Mcoo-Flight-Simulator/releases

## 仓库结构

`main` 分支：

```text
client/
  source/      客户端源码
  releases/    客户端历史版本
```

`server` 分支：

```text
server/
  source/      服务端源码
  releases/    服务端历史版本
```

## 构建

客户端：

```text
cd client/source
gradle build
```

客户端简单面板需要把 HiOre 官方 Release 放到：

```text
client/source/libs/hiore-26.46.57+26.2.jar
```

服务端：

```text
git switch server
cd server/source
gradle build
```

`libs/`、`build/`、`dist/` 不提交。

## 许可

客户端和服务端源码使用 MIT License，见 `LICENSE`。

HiOre 是独立的 LGPL-3.0-only 前置，不并入本项目 jar。

FlightAssistant、Do a Barrel Roll 等第三方组件见 `NOTICE.md`。
