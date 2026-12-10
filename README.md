# Mcoo Flight Simulator Server

Minecraft **26.2 / Fabric** 服务端伴生模组。

当前版本：

```text
26.2.13+mc26.2
```

这是 `server` 分支，只包含服务端内容。客户端在默认 `main` 分支，当前客户端版本为 `26.7.1+mc26.2`。

## 必要前置

| 前置 | 版本要求 |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | ≥ 0.19.3 |
| Fabric API | 0.160.0+26.2 |
| Java | 25 |

服务端不需要 HiOre，也不需要客户端侧的前置。

## 安装

1. 服务端安装 Fabric Loader 0.19.3+ 和 Fabric API。
2. 把以下 jar 放入服务端 `mods/`：

```text
mcoo-flight-simulator-server-26.2.13+mc26.2.jar
```

3. 按需编辑：

```text
config/elytra_flight_simulator/navdata.json
```

## 作用

- 向安装客户端模组的玩家下发统一导航数据
- 可选下发地形瓦片
- 未安装客户端模组的玩家不会收到自定义数据包

客户端模组不会打进服务端 jar。

## 数据格式

```json
{
  "airports": [
    { "id": "ZSSS", "name": "虹桥", "x": 0, "z": 0, "elevation": 64 }
  ],
  "navaids": [
    { "id": "PUD", "name": "浦东", "x": 900, "z": -500, "altitude": 180 }
  ]
}
```

- `id` 必填且不能重复
- `x` / `z` 是方块坐标
- `elevation` / `altitude` 是方块高度
- `airports` 同时用于起飞机场和降落机场
- `navaids` 可以重复经过同一导航点

## 更新

修改 JSON 后执行：

```text
/reload
```

## 下载

正式发布：

https://github.com/RSDPolarbear/Mcoo-Flight-Simulator/releases

## 构建

```text
cd server/source
gradle build
```

## 许可

本项目整体以 **GPL-3.0-only** 发布，见根目录 `LICENSE` 与 `NOTICE.md`。
26.2.13 相对 26.2.12 只有许可元数据变动，协议、payload 与数据格式不变。
