# Mcoo Flight Simulator Server

Fabric 服务端伴随模组。它把服务端统一维护的机场/导航点 JSON 和可选地形瓦片
下发给安装了「Mcoo 飞行模拟」客户端模组的玩家；原版客户端 / 没装客户端模组的
玩家不会被发送任何自定义包，可以正常进入服务器。

客户端模组和服务端模组是两个独立 jar：

- 客户端：`mcoo-flight-simulator-26.7.1+mc26.2.jar`
- 服务端：`mcoo-flight-simulator-server-26.2.13+mc26.2.jar`

## 安装

1. 服务端安装 Fabric Loader 0.19.3+ 和 Fabric API。
2. 把 `mcoo-flight-simulator-server-26.2.13+mc26.2.jar` 放进服务端 `mods/`。
3. 编辑：

```text
config/elytra_flight_simulator/navdata.json
```

## 数据格式

```json
{
  "airports": [
    { "id": "ZSSS", "name": "虹桥", "x": 0, "z": 0, "elevation": 64 }
  ],
  "navaids": [
    { "id": "PUD", "name": "浦东台", "x": 900, "z": -500, "altitude": 180 }
  ]
}
```

- `id` 必填且不能重复
- `x` / `z` 是方块坐标
- `elevation` / `altitude` 是方块高度
- `airports` 同时用于起飞机场和落地机场
- `navaids` 可以重复经过同一个

机场可以选择性带一条跑道/盲降数据。推荐给两端入口，机场坐标用中点：

```json
{
  "id": "ZSSS", "name": "虹桥", "x": 0, "z": -100, "elevation": 64,
  "runway": {
    "glideslope": 3.0,
    "decisionHeight": 8,
    "ends": [
      { "name": "南端", "x": 0, "z": 0, "elevation": 64, "heading": 0 },
      { "name": "北端", "x": 0, "z": -200, "elevation": 64, "heading": 180 }
    ]
  }
}
```

`heading` 是进近航向（罗盘：0=北、90=东、180=南、270=西，非轴向会吸附）；
省略时由两端坐标推导。没有 `runway` 时客户端用“最后一个导航点 → 机场”的航向。

## 地形下发（可选）

把地形生成器输出的整个文件夹放到：

```text
config/elytra_flight_simulator/terrain/
├─ index.json
├─ jxs.png
└─ csd.png
```

服务器启动或 `/reload` 时读取 `index.json`，玩家 JOIN 时自动按 24 KB 分块发送所有
瓦片。客户端缓存到 `config/elytra_flight_simulator/terrain/server/`，并优先使用
服务端地形；断线后清除这份缓存。

- `index.json` 里引用的 PNG 必须和它放在同一层
- 单个 PNG 上限 8 MB，整个地形包上限 48 MB
- 文件名只允许字母、数字、`_`、`-`、`.`
- 客户端没装模组时不会发送
- 旧版 companion 不会发送地形，玩家只能手动放本地 `terrain/`

## 更新

修改 JSON 后执行：

```text
/reload
```

服务端会重新读取文件并推给所有安装了客户端模组、且注册了通道的在线玩家。
玩家重新进服时也会收到当前版本。

## 行为

- 服务端文件缺失/无效：不发送，客户端继续用本地
  `config/elytra_flight_simulator/navdata.json`
- 客户端没装模组：`canSend` 为 false，不发送，正常游戏
- 客户端装了模组但服务端没装伴随模组：客户端用本地配置

## 许可

本项目（客户端与服务端）整体以 **GPL-3.0-only** 发布，见 `LICENSE` 与 `NOTICE.md`。
