# Mcoo Flight Simulator

Minecraft **26.2 / Fabric** 模拟飞行模组。

| 组件 | 当前版本 | 说明 |
|---|---|---|
| 客户端 | **26.8.0+mc26.2** | 默认 `main` 分支 |
| 服务端 | **26.2.13+mc26.2** | 独立 `server` 分支 |

客户端提供 Airbus 高度呼号、FlightAssistant 飞行辅助、HUD 信息、ILS 提示，以及简单/硬核两套面板。

服务端是独立的 Fabric 伴生模组，用于向安装了客户端的玩家下发统一导航数据和可选地形。

## 必要前置

### 客户端

| 前置 | 版本要求 | 是否必需 |
|---|---|---|
| Minecraft | 26.2 | 必需 |
| Fabric Loader | ≥ 0.19.3 | 必需 |
| Fabric API | 0.160.0+26.2 | 必需 |
| Java | 25 | 必需 |
| [HiOre](https://github.com/GeminiAlpha-1/HiOre) | ≥ 26.52.60 | **必需**，独立前置，不内嵌 |
| YACL | 3.9.6+26.2 | 必需（FlightAssistant 依赖） |
| Architectury | 21.0.3 | 必需（FlightAssistant 依赖） |
| Fabric Language Kotlin | 1.13.13+kotlin.2.4.10 | 必需（FlightAssistant 依赖） |
| ModMenu | 20.0.2 | 可选 |

FlightAssistant 已打包进客户端 jar，**不要再单独安装**。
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

### 客户端

1. 安装 Fabric Loader 0.19.3+ 和 Fabric API。
2. 把以下文件放入 `mods/`：

```text
Mcoo-Flight-Simulator-26.8.0+mc26.2.jar
hiore-26.52.60+26.2.jar
```

3. 安装 YACL、Architectury、Fabric Language Kotlin。
4. 删除旧的 `airbus-callouts-*.jar`，不要重复安装 FlightAssistant。
5. 可选安装 ModMenu。
6. 想要桶滚 / 滚筒视角：另外安装 Do a Barrel Roll（不装也不影响本模组）。

### 服务端

1. 安装 Fabric Loader 0.19.3+ 和 Fabric API。
2. 把服务端 jar 放入 `mods/`：

```text
Mcoo-Flight-Simulator-Server-26.2.13+mc26.2.jar
```

3. 按需编辑：

```text
config/elytra_flight_simulator/navdata.json
```

服务端没有安装客户端模组的玩家不会收到自定义数据。

## 最新更新：26.8.0

### 客户端

- **移除内嵌 Do a Barrel Roll**：删除嵌套 jar、反射桥与全部滚筒 / 倾斜转弯功能
- 简单面板移除「滚筒飞行」分区、灵敏度 / 阻尼滑条与手柄接管设置；硬核面板移除 `ROLL` 卡片
- 飞行载具的视角滚转由飞机模组自己实现；想要桶滚 / 滚筒视角的玩家单独安装 DaBR 即可，与本模组互不依赖
- **Cicada 不再是必需前置**（它只服务于内嵌 DaBR）
- 许可声明简化：jar 内只内嵌 FlightAssistant（LGPL-3.0-only）
- 服务端保持 `26.2.13`，无需更新

## 26.7.2 主要内容

### 客户端

- 整理 `NOTICE.md` 第三方声明（精简为项目许可 + 内嵌组件声明两部分）
- 重新构建发布；功能、界面与 26.7.1 完全一致，无行为变更
- 服务端保持 `26.2.13`，无需更新

## 26.7.1 主要内容

### 客户端

- 项目整体许可改为 **GPL-3.0-only**（客户端与服务端一致），不再使用「MIT 源码 + 内嵌 GPL 组件」的双层许可说明
- 关于页更新：GPL-3.0 说明、不提供担保、内嵌组件许可、源码与许可证地址
- 内嵌的 Do a Barrel Roll 仅改动 `fabric.mod.json`（移除 ModMenu 入口）；修改后的文件与复现脚本随 jar 提供，满足 GPL 源码可获取性
- jar 内新增 `NOTICE_*.md`，与 `licenses/GPL-3.0.txt`、`licenses/LGPL-3.0.txt` 一起分发
- 服务端同步为 `26.2.13`（仅许可元数据变动，协议与数据格式不变）

## 26.7.0 主要内容

### 客户端

- 简单面板新增「设置 / 关于」两个页签（HiOre `OreTabs`）
  - 设置页保留原来的全部选项，仍然单页滚动
  - 关于页显示模组名、运行时版本、简介、许可与致谢
- 标题栏排版保持：菜单按钮在左上、硬核按钮在右上
- 服务端保持 `26.2.12`，无需更新
## 26.6.0 主要内容

### 客户端

- 接入 **HiOre 26.52.60** 的跨模组界面切换（E6）
  - 简单面板注册进 `HiOreScreenRegistry`，其他 HiOre 模组的切换器里能看到本模组
  - 标题栏新增菜单按钮，打开左侧切换抽屉，直接跳到其他模组的界面
  - 需要 HiOre **26.52.60+**；旧版本 HiOre 会导致依赖不满足
- 其余功能不变：高度呼号、FlightAssistant、Do a Barrel Roll、EFB/飞行计划/导航、简单/硬核面板
- 服务端保持 `26.2.12`，无需更新

## 26.5.0 主要内容

- **PAPI 功能已移出本模组**：删除 PAPI 灯头识别、每帧渲染和相关契约文档
  - PAPI 红白显示改由独立的 PAPI 模组实现，本模组不再识别 `block_display` 灯头
  - 不再需要为了 PAPI 安装 Mcoo-Lights-Addition；未安装独立 PAPI 模组时，灯保持数据包原本的最近玩家逻辑
- 高度呼号、FlightAssistant、Do a Barrel Roll、EFB/飞行计划/导航、简单/硬核面板均不受影响
- 服务端保持 `26.2.12`，无需更新

### 26.3.13 主要内容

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

### 26.3.13 服务端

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
client/source/libs/hiore-26.52.60+26.2.jar
```

服务端：

```text
git switch server
cd server/source
gradle build
```

`libs/`、`build/`、`dist/` 不提交。

## 许可

本项目（客户端与服务端）整体以 **GPL-3.0-only** 发布，见 `LICENSE`。
再分发时需按 GPL-3.0 提供对应源码，并保留 `NOTICE.md` 中的第三方声明。

HiOre 是独立的 LGPL-3.0-only 前置，不并入本项目 jar。

内嵌 FlightAssistant（LGPL-3.0-only）的声明见 `NOTICE.md`。
Do a Barrel Roll 不再内嵌；需要桶滚的玩家自行安装（GPL-3.0），本模组不依赖、不读取它的配置。
