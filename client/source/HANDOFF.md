# 开发交接 / HANDOFF

> **本文停留在 0.1.0 时期，仅作历史参考。** 当前状态、版本与约束请看
> [`../docs/NEW_SESSION.md`](../docs/NEW_SESSION.md)。26.8.0 起 Do a Barrel Roll 已从本模组移除，
> 下文与 DaBR / 滚筒相关的段落均已过时。

最后更新：2026-11-19
当前版本：`0.1.0+mc26.2`
显示名：**鞘翅模拟飞行**（英文：Elytra Flight Simulator）
内部 mod id：**elytra_flight_simulator**

> 新会话接手时先读这一份，再读 `README.md`。旧的 `better_elytra_flight` 版本已经归档，不再继续开发。

---

## 1. 一分钟接手

- 主项目：`E:\Harness\Mcoo-Flight-Simulator\client`
- 发布 jar：`E:\Harness\Mcoo-Flight-Simulator\client\dist\鞘翅模拟飞行-0.1.0+mc26.2.jar`
- 当前安装：`E:\Minecraft\PCL\.minecraft\versions\26.2-Fabric 0.19.3\mods\[鞘翅模拟飞行]elytra-flight-simulator-0.1.0+mc26.2.jar`
- 新配置：`config/elytra_flight_simulator.json`
- 旧配置（只保留，不再读写）：`config/better_elytra_flight.json`
- 旧 ID 归档：`E:\Harness\_archive\更好的鞘翅飞行-旧ID版`
- 服务端伴随模组：`E:\Harness\Mcoo-Flight-Simulator\client-server`
- 全量备份：`E:\Harness\Mcoo-Flight-Simulator\backups\鞘翅模拟飞行-全量备份-2026-11-19.zip`

只允许安装一个版本；不要同时放新 ID 和旧 ID jar，否则内置的 FlightAssistant / Do a Barrel Roll 会重复加载。

---

## 2. 构建

环境：

- Minecraft 26.2（未混淆，无 mappings）
- Fabric Loader 0.19.3
- JDK 25：`C:\Users\Lenovo\AppData\Roaming\.minecraft\runtime\java-runtime-epsilon`
- Gradle 9.9.1：`E:\Harness\_tools\gradle-9.9.1\bin\gradle.bat`

```powershell
$env:JAVA_HOME = "C:\Users\Lenovo\AppData\Roaming\.minecraft\runtime\java-runtime-epsilon"
& "E:\Harness\_tools\gradle-9.9.1\bin\gradle.bat" -p "E:\Harness\Mcoo-Flight-Simulator\client" build --no-daemon --console=plain
```

产物：

```text
build\libs\elytra-flight-simulator-0.1.0+mc26.2.jar
```

安装：

```powershell
Copy-Item "E:\Harness\Mcoo-Flight-Simulator\client\build\libs\elytra-flight-simulator-0.1.0+mc26.2.jar" `
  "E:\Minecraft\PCL\.minecraft\versions\26.2-Fabric 0.19.3\mods\[鞘翅模拟飞行]elytra-flight-simulator-0.1.0+mc26.2.jar" -Force
```

---

## 3. 项目结构

```text
src/main/java/dev/betterelytra/
  BetterElytraFlight.java          MOD_ID / MOD_NAME / id()
  BetterElytraFlightClient.java    entrypoint、按键、tick、debug screen
  BetterElytraPreLaunch.java       首次启动 seed 默认配置
  callout/                         高度呼号引擎、跟踪器、音效
  config/                          BetterElytraConfig、Defaults
  gui/
    BetterElytraScreen.java        简洁模式（标签页）
    HardcorePanelScreen.java       硬核电门面板
    panel/                         PanelSwitch / PanelKnob / ThreeWaySwitch /
                                   PanelButton / PanelTextField / BindSpot / PanelStyle
  integration/
    FlightAssistantBridge.java     FA 配置/安全/HUD/告警音量/设置屏幕
    FlightAssistantControlBridge.java FA 计算机、HUD 模块、自动驾驶、飞行计划、存档对话框
    BarrelRollBridge.java          DaBR 配置读写与裁剪
src/main/resources/
  fabric.mod.json                  id = elytra_flight_simulator
  assets/elytra_flight_simulator/  图标、声音、lang
  defaults/                        默认配置快照
  META-INF/jars/                   嵌套 FA 3.2.0 与修改过的 DaBR 3.8.4
docs/                              截图
dist/                              发布 jar
```

---

## 4. 当前 UI

### 简洁模式

- 标签页：飞行辅助 / 滚筒飞行
- 左上角按钮：硬核面板
- 黑色半透明内容面板：顶部在标签栏下方，底部在“完成”按钮上方，不再重叠

### 硬核模式

布局顺序（从上到下）：

1. `DISPLAYS`（左）｜ `COMPUTERS`（右）
2. `CALL OUTS`（左）｜ `FLIGHT DIRECTOR`（右）
3. `ROLL` ｜ `AUTOFLIGHT` ｜ `FLIGHT PLAN`
4. `KEY BIND`

尺寸/细节：

- 面板 `TOP=26`、`MARGIN=3`、`GAP=2`
- DISPLAYS 宽约 300、6 列 × 3 行；COMPUTERS 占剩余宽度、6 列 × 3 行；两张卡高度 86
- CALL OUTS 宽 310、高 84，两排：
  - 第一排：总开关 + 100/50/40/30/20/10/5
  - 第二排：AIRBUS 音效在左、音量旋钮在右（旋钮中心在 10 和 5 中间）
- FLIGHT DIRECTOR 占剩余宽度（约 322）、高 84：
  - 3 个电门格子 84×40，告警音量旋钮 44×44
  - 电门矩形与旋钮圆心对齐在同一水平线
  - FA 设置按钮整行贴底
- ROLL 宽 130、高 132；AUTOFLIGHT 宽 300、高 132；FLIGHT PLAN 占剩余约 200
- AUTOFLIGHT：
  - 飞行指引 / 自动油门 / 自动驾驶居中
  - 推力/垂直/水平三挡电门宽 74，与下方输入框对齐
  - 三列整体居中
  - 输入框从 `y0+70` 开始，底部只留很小边距
- FLIGHT PLAN 竖排 5 个按钮：创建计划 / 编辑当前 / 保存 / 载入 / 清除
- KEY BIND 在面板最下方，滚动/拖动才能看到

硬核面板的模块标签是**固定中文映射**，不随客户端语言变化；为了压缩宽度删过两处：

- `地速和垂直速度` → `地速与垂速`
- `HUD显示数据` → `HUD数据`

---

## 5. 功能状态

### 已完成

- Airbus 高度呼号 100/50/40/30/20/10/5，可单独开关、音量、下降才响、起飞静音、重新武装
- Airbus 失速 / PULL UP 音效替换（FA 负责检测，模组替换 AlertData 的音效）
- 简洁 / 硬核双 UI，左上角切换，`uiMode` 持久化
- 硬核面板：
  - FA 总开关 / HUD / 安全 / 告警音量 / FA 设置
  - 每个 HUD 显示、每个计算机一个电门，直接读写 FA 模块
  - 自动驾驶：FD/AT/AP，三挡模式，目标速度/爬升/下降/俯仰/高度/航向/X/Z 输入框
  - 飞行计划：航图式新计划（机场→导航点→机场），可保存/载入自己的计划
  - 滚筒：滚筒/倾斜/反转，3 个灵敏度 + 3 个阻尼旋钮
- DaBR 裁剪：推进、服务器选项、地平线、动量、自动回正、彩蛋等强制关闭；倾斜转弯保留可开关
- 客户端模组；服务端可选安装伴随模组统一下发导航数据

### 尚未自动验证

- 新航图的选择/创建/确认流程已实际点击验证（虹桥→浦东台→浦东，FA 适配激活成功）
- 保存/载入按钮和计划列表页尚未逐项自动点击验证
- 服务端伴随模组只做了构建/编译验证，尚未连真实 Fabric 服务端做联机测试
- 所有 DISPLAYS / COMPUTERS 电门逐个切换
- 旧配置自动迁移的真实“只有旧配置”用例（代码已编译；主实例是手动预复制配置后启动的）

---

## 6. 配置与兼容

`config/elytra_flight_simulator.json` 字段：

| 字段 | 默认 | 说明 |
|---|---|---|
| `enabled` | true | 呼号总开关 |
| `volume` | 1.0 | 呼号音量 |
| `descendingOnly` | true | 只在下滑时播报 |
| `startupSilenceMs` | 3000 | 起飞静音 |
| `airbusAlertSounds` | true | 替换 FA 失速/PULL UP 音效 |
| `bankingEnabled` | true | DaBR 倾斜转弯 |
| `uiMode` | simple | simple / hardcore |
| `callouts` | 全 true | 每个高度单独开关 |

兼容性说明：

- 内部 id、资源命名空间、声音 ID、配置路径都已经是 `elytra_flight_simulator`
- **快捷键注册名故意保留旧名** `key.better_elytra_flight.open_menu`，避免 `options.txt` 里的绑定丢失；不要随手改
- 屏幕翻译键仍使用 `screen.better_elytra_flight.*`，纯内部键名，不影响显示
- `Defaults.seed()` 会把旧的 `better_elytra_flight.json` 复制成新配置，旧文件不删
- FA / DaBR 的配置仍由它们自己管理，不迁移

---

## 7. 已知问题 / 注意

- FA 的 HUD 在 47.5°、-2.2°、-38.5° 有三条固定俯仰参考虚线（看起来在 50/0/-40 附近），这是 FA 3.2.0 自带的，不是本模组加的；用户已接受保留。
- DISPLAYS/COMPUTERS 的标签是硬编码中文；英文客户端也会显示中文。
- FLIGHT DIRECTOR 的电门格子是 84×40 的整块矩形，靠矩形中心与旋钮圆心对齐；以后调整高度时要同时改 `PanelSwitch` 的格子高度，不然会破坏对齐。
- 原生文件对话框会阻塞渲染线程，测试时不要连续点。
- `debug_open.ps1` 结束时可能强制结束所有 Java 进程；**用户游戏开着时不要运行**。
- `test_hardcore_capture.ps1` 会在隔离目录 `_test2` 启动，只杀测试进程；它读取 `E:\Harness\Mcoo-Flight-Simulator\tests\build\better-elytra-flight.jar`，测试前把新 jar 复制进去。

---

## 8. 后续可做

- 世界地图/小地图航路联动（之前提过，暂缓）
- 如需完全切换翻译键/快捷键 ID 到新命名空间，需做 options.txt 绑定迁移
- 如需去掉 FA 的三条固定俯仰参考虚线，需要补丁嵌套 FA 或 Mixin
- 重新打包桌面整合包（当前 `dist` 只放单 jar，未重打整合包）

---

## 9. 备份

- 全量备份：`E:\Harness\Mcoo-Flight-Simulator\backups\鞘翅模拟飞行-全量备份-2026-11-19.zip`
- 校验：同目录 `.sha256`
- 备份说明：`E:\Harness\Mcoo-Flight-Simulator\backups\备份说明.txt`
- 备份内容包含主项目、旧 ID 归档、脚本、截图、当前 jar/配置
- 不包含 `.gradle`、`_tools` Gradle 发行版、`_test2` 测试游戏目录

---

## 10. 常用测试脚本

- `E:\Harness\debug_open.ps1`：主实例启动并打开指定界面（`hardcore` / `simple` / `fa` / `fapanel`）
- `E:\Harness\test_hardcore_capture.ps1`：隔离 `_test2` 启动，截图硬核面板
- `E:\Harness\autoflight_test.ps1`：点击三挡电门/输入框
- `E:\Harness\drag_test.ps1`、`hardcore_test.ps1`：旧的拖动/点击测试，布局改动后坐标可能已过期

截图目录：`E:\Harness\Mcoo-Flight-Simulator\tests\captures`

---

## 11. 2026-11-19 新飞行计划 / 服务端导航数据

旧的 FA 起飞/航路/到达/保存/载入 UI 已从本模组移除。现在的计划流程：

1. `创建计划` 打开航图式网格地图（不依赖 Xaero）
2. 依次点：起飞机场 → 可选若干导航点 → 落地机场
   - 无导航点直飞时，FA 最后目标默认 `arrival.elevation + 60`
   - 有导航点时，最后目标沿用最后一个导航点的高度
3. `创建计划` 确认后，内部转换成 FA `FlightPlan` 并 `planComputer.load(...)`
4. `编辑当前` / `保存` / `载入` / `清除` 管理自己的计划

### 客户端文件

```text
src/main/java/dev/betterelytra/nav/
  NavData.java            airports/navaids 数据类
  NavDataStore.java       服务端 > 本地 > 内置空数据；断线回退本地
  NavDataPayload.java     elytra_flight_simulator:navdata 的 S2C payload

src/main/java/dev/betterelytra/flightplan/
  RoutePlan.java          departure + navaids + arrival
  PlanStore.java          config/elytra_flight_simulator/plans/*.json（同名不同航线自动加 (2)）
  PlanManager.java        当前计划/保存/载入/清除
  FlightPlanAdapter.java  新计划 → FA FlightPlan 反射适配

src/main/java/dev/betterelytra/gui/
  FlightPlanMapScreen.java 网格航图 + 选择流程
  FlightPlanListScreen.java 已保存计划列表

config/elytra_flight_simulator/navdata.json
docs/navdata.example.json
```

本地数据优先级：服务端 payload > 本地 navdata.json > 内置空数据。

### 地形瓦片（可选，离线生成）

- 客户端读取 `config/elytra_flight_simulator/terrain/index.json` 和同名 PNG
- 生成器：`E:\Harness\Mcoo-Flight-Simulator\tools\terrain-generator\terrain_generator.py` / 便携版 exe
- 输入服务器存档的 `region/*.mca` + navdata，输出机场周边高程着色图 + 10 格等高线
- 航图在网格下方叠加瓦片，右上角显示「地形已加载」
- 当前是“服主生成一次，玩家复制 terrain 文件夹”的分发方式；companion 暂不下发地形

核心文件：

```text
src/main/java/dev/betterelytra/map/TerrainTileStore.java
src/main/java/dev/betterelytra/gui/FlightPlanMapScreen.java  drawTerrain()
src/main/java/dev/betterelytra/gui/FlightPlanProfileScreen.java 航线高度剖面
```

### 服务端伴随模组

项目：`E:\Harness\Mcoo-Flight-Simulator\client-server`

```text
src/main/java/dev/betterelytra/server/
  ElytraFlightServer.java      注册 payload / JOIN / SERVER_STARTED / END_DATA_PACK_RELOAD
  NavDataService.java          读取/校验/缓存/下发/广播
  network/NavDataPayload.java  与客户端同 channel 的 payload
  network/NavData.java         服务端校验 DTO
```

- 服务端文件：`config/elytra_flight_simulator/navdata.json`
- `/reload` 后重新读取并广播
- 只给 `ServerPlayNetworking.canSend(player, TYPE)` 为 true 的玩家发送
- 原版/没装客户端模组的玩家不会收到包，可以正常进服
- 服务端没装伴随模组时，客户端用本地配置

构建：

```powershell
& "E:\Harness\_tools\gradle-9.9.1\bin\gradle.bat" -p "E:\Harness\Mcoo-Flight-Simulator\client-server" build --no-daemon --console=plain
```

产物：

```text
E:\Harness\Mcoo-Flight-Simulator\client-server\build\libs\elytra-flight-simulator-server-0.1.0+mc26.2.jar
```

### 已验证

- 客户端地图选择：虹桥 → 浦东台 → 浦东，current.json 生成，
  `Activated route plan ZSSS-ZSPD: ZSSS -> [PUD] -> ZSPD`，FA 适配成功
- 空 navdata 时地图显示提示
- 客户端/服务端两个 jar 均构建成功

### 待验证 / 注意

- 保存/载入按钮和计划列表页未做逐项自动点击
- 服务端联机（Fabric server + 原版客户端 + mod 客户端）未做真实联机测试
- 航图默认是坐标网格；可选加载离线地形瓦片，但还没有服务端自动同步
- 导航点 JSON 是只读数据，地图上不能新建机场/导航点
- 计划文件在客户端，跨服务器使用需确认 ID 仍存在

---

## 13. 单键绑定

`KeyCombos` 现在只是单键绑定的辅助类：

- 所有快捷键都直接写回原生 `KeyMapping`，不再使用组合键或合成点击
- UI 捕获：点击绑定位后按一个新键立即完成；Esc 取消
- 旧的 `keyCombos` 多键配置在首次启动时迁移为第一个键，然后清空
- 菜单打开键再次按下会关闭菜单；Esc 仍然可用
- 数字输入框获得焦点时，不会把输入当成关闭菜单的快捷键

---

## 12. 盲降（ILS）

已加在 `AUTOFLIGHT` 顶部、`自动驾驶`右边的「盲降」开关。

实现文件：

```text
src/main/java/dev/betterelytra/flightplan/IlsController.java
src/main/java/dev/betterelytra/flightplan/FlightPlanAdapter.java  activateIls(...)
src/main/java/dev/betterelytra/nav/NavData.java                   Airport.runway / Runway
src/main/java/dev/betterelytra/gui/HardcorePanelScreen.java       AUTOFLIGHT 第四个开关
```

行为：

- 需要当前计划完整，且落地机场存在
- 打开开关时自动接通 `飞行指引 / 自动驾驶 / 自动油门`，三个模式切到 `计划`
- 生成一条直线进近计划：
  - 捕获 600 格、外指点 400 格、内指点 100 格
  - 外指点离地约 26 格，内指点离地 10 格，入口穿越高度 5 格
  - 最后一段：内指点 → 落地机场（非零长度，避免 NaN）
- 跑道航向会吸附到最近的 0/90/180/270（MC 方块跑道只能轴向）
- 到 `airport.elevation + decisionHeight` 且距机场 600 格内时自动断开 AP/AT，
  并提示「盲降断开，人工拉平」
- 进入捕获窗口（距入口 30–600 格、横向偏差 ≤120 格、航向差 ≤40°、
  垂直偏差 -45..+30 格）时，会显示「盲降可接通」并播放一次提示音
- 手动关开关时会断开 AP/AT
- 如果机场没有 `runway` 数据，用最后导航点 → 机场的航向推导，
  固定 3° 直线：外指点离地 31 格、内指点 10 格、入口穿越 5 格，决断高度 10
- 航图显示：每端外/内进近点画成只读十字和「南端 外/内」标签，
  不参与点选/计划；选中落地机场后画进近参考线
- 不提供全自动落地/拉平；到 DH 必须人工操作

机场 JSON 可选。推荐两端入口，机场坐标用中点：

```json
"runway": {
  "decisionHeight": 8,
  "ends": [
    { "name": "南端", "x": 0, "z": 0, "elevation": -60, "heading": 0 },
    { "name": "北端", "x": 0, "z": -200, "elevation": -60, "heading": 180 }
  ]
}
```

`heading` 是飞向该入口的进近航向（罗盘：0=北、90=东、180=南、270=西）；
省略时由两端坐标推导。机场坐标是两端中点；盲降自动选最近/最对齐的一端。
旧单端 `"runway": {"heading":...}` 仍兼容，此时机场坐标就是入口。

已验证：

- 客户端构建成功
- 硬核面板 AUTOFLIGHT 已显示四个开关（飞行指引/自动油门/自动驾驶/盲降）

尚未验证：

- 真实飞行中的 ILS 捕获/下滑道跟随（需要实际进近测试）
- 多跑道、跑道入口偏移、复飞逻辑都未做


