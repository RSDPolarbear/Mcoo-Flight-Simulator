# Mcoo Flight Simulator

> **第一次用 / 遇到问题**：先看 [`docs/用户手册.md`](docs/用户手册.md)（安装、按键、两个面板、HUD、飞行计划、
> 自动驾驶、盲降、与飞机模组联动、按现象排查）；也可以直接看配图 PDF
> [`docs/用户手册-26.18.1.pdf`](docs/用户手册-26.18.1.pdf)（含面板 / 航图 / HUD 截图）。
> 开发交接、当前 UI 尺寸和已知问题见 [`HANDOFF.md`](HANDOFF.md)。

一个面向 Minecraft **26.2 / Fabric** 的客户端飞行模拟整合模组：把 Airbus 高度呼号与
FlightAssistant 的飞行辅助收进同一个 jar、同一套设置界面。未装飞机模组时使用玩家基础数据；
安装 **Fly Me to the Mcoo**（≥ `26.37.69+26.2`）后，骑乘它的载具时 HUD 自动切换为飞机遥测
（姿态 / 速度 / 高度 / 航向 / 垂直速度 / 坡度），下机自动回退基础仪表。

## 功能

### 飞行辅助页
- **Airbus 高度呼号**：100 / 50 / 40 / 30 / 20 / 10 / 5（格 = 米，等效英尺刻度）。
- **HUD 独立开关**：HUD 开关不再依赖滑翔 / 鞘翅状态；开启后在地面、滑翔或载具上都显示
  基础仪表（航向 / 速度 / 高度 / 垂直速度 + 告警）。
- **完全数据模式**：安装了 Fly Me to the Mcoo（≥ `26.37.69+26.2`，API 1.2）并骑乘其载具时，
  HUD 自动改用飞机遥测（姿态仪 + 速度带 / 高度带 / 航向刻度 + 垂直速度 + 雷达高度 +
  地速 / 坐标），坡度随飞机倾斜，第三人称也有效；下机、换乘、断线或 FMTM 版本过旧时
  自动回退基础仪表，无需手动切换。
- **HUD 接管**：骑乘 FMTM 载具且拿到载具状态后，只隐藏 FMTM 的五行数值面板（低油 / 低耐久
  横幅、提示音、MouseFlight 准星保留），并把「推力 / 鞘翅耐久 / 烟花数量」换成
  油门 / 飞机耐久 % / 燃料 %（标签只改后两个）；下机或无状态时完全恢复。
- **载具自动驾驶 / 自动油门**：只在驾驶 FMTM 载具时可用；AP/AT 通过平台输入接管，
  断开、下机或断线当 tick 交还原生键鼠。AT 需与 AP 同时接通。26.13.1 起**正常飞行只保持推力**
  （爬升% / 巡航% / 下降%），只有进近段才减速并保持**落地机场的进近速度**（`approachSpeed`，
  26.14.0 起航点不再带速度），不再用统一空速限制不同飞机。26.14.1 起「下降%」默认 60，且下降段
  速度低于失速裕度（载具包 `stallSpeed×1.2`，未声明时按爬升/巡航参考速度的 65%）会自动补推力，
  避免喷气机在下降段速度掉到失速以下坠地。26.15.3 起进近速度保持改为推力空间平滑闭环
  （按飞机模组公开的 `engineSpeed` 归一化、命令限速 0.3/s），不再出现推力 0↔100% 反复横跳。
  26.15.4 起自动油门 / 自动驾驶只能在驾驶飞行载具且离地后接通；在地面点击面板对应开关会提示
  「离地后才能接通…」并保持关闭，断开始终允许。
- **多跑道 / 斜向跑道（26.16.0）**：一个机场支持 0..N 条跑道，每条 2 个端、任意 0..359° 航向；
  航图会画全部跑道线与进近参考点，落地机场自动补点遍历所有跑道端。航图上可点「选择落地端」把
  落地端显式写进计划（`arrivalRunwayId / arrivalEndId`）；盲降优先用显式端，否则按最后进近点
  绑定的端、再按实时位置/航向选端，提示标签带跑道名与端名，下滑道固定 3°；EFB 机场页可翻看
  多条跑道、逐跑道显示 DH 与记录下滑道。
- **自由视角兼容**：驾驶载具时按住飞机模组的自由视角键（Fly Me to the Mcoo 默认左 Alt）可以转动
  视角，自动驾驶 / 自动油门 / 飞行指引保持接通，不会再被「转头」当成手动接管；松开后视角回到机头方向。
- **只认飞行载具**：完全数据 HUD / 载具能力按飞机模组的飞行 profile 判断（飞机、旋翼机、飞艇、
  四轴、直升机、飞船）。地面载具（例如矿车代理的卡丁车）不会进入载具模式——HUD 保持基础仪表，
  AP/AT 也不会接管。载具模组以后更新地面载具不需要本模组跟着改。
- **HUD 快捷键**：默认 `H` 切换 HUD（等同面板里的 HUD 开关，设置会保存），可在两个面板的按键区改绑。
- **载具告警**：失速 / 超速 / 最高高度 / 发动机失效 / 近地 / 下滑道等只在载具模式显示；
  载具包没声明的包线值不会猜阈值。Airbus 呼号也只在载具 AGL 下降时播报。
- **FA 开关记忆**：FA 总开关 / HUD / 安全功能的改动会自动写回 FA 配置，重启后保留；FA 自带快捷键切换也会保存
- **HUD 透明度**：原 FlightAssistant HUD 的绿色、白色和咨询色文字/线条降到 50% 透明度；黄色/红色告警保持实心，便于识别
- **HUD 落地机场距离**：屏幕顶部居中、无底色的绿色文字，显示当前计划落地机场的名称和水平距离；按 F1 时原版 HUD 正常隐藏，但模组绿色 HUD（含机场距离）保留
- **盲降提示**：F1 隐藏原版 HUD 时，「盲降可接通」以及已接通/断开/接通失败等瞬态提示仍显示在顶部；
  盲降只在驾驶载具且已离地后接通，地面滑行时不会提示或接通；多跑道机场按显式落地端 →
  最后进近点绑定端 → 实时位置评分选端，支持斜向跑道
- **飞行检查单**：[docs/FLIGHT_CHECKLISTS.md](docs/FLIGHT_CHECKLISTS.md)（起飞前、巡航、盲降、复飞、异常）
- **高度呼号页**：集中放置高度呼号总开关、音量、100/50/40/30/20/10/5 阈值与 Airbus 告警音效开关。
  - 只在驾驶 FMTM 载具、且下降穿越阈值时播报；每个高度每次下降只播一次。
  - 爬升到阈值上方 5 格后自动重新武装（复飞后 100 会再次响起）。
  - 起飞后 3 秒静音，避免刚起滑就喊「100」。
  - 每个呼号可单独开关，音量可调。
- **Airbus 告警音效**：把 FlightAssistant 的失速（full stall）与 PULL UP 告警音
  替换成 Airbus 的采样，检测逻辑、HUD 显示、保护功能仍然由 FlightAssistant 负责，
  因此不会出现两套告警同时响。
- **FlightAssistant 开关与快捷键**：FA 总开关 / HUD / 安全功能、告警音量位于「飞行辅助 > 通用」；
  FA 的子页按「通用 / 失速 / 虚空 / 下沉 / 障碍 / 下滑 / 烟花」排列，修改后立即保存；
  FA 的所有键位都可以在「按键」页直接重绑。独立 FA 设置页已经取消，硬核面板的
  「FlightAssistant 设置」也会跳到简单面板的「飞行辅助 > 通用」。

### EFB 电子飞行包
- 默认按键：`O`（可在快捷键页重绑）
- 平板界面，五个页签：总览 / 计划 / 机场 / 检查单 / 状态
- 只读信息，不直接控制飞机；可从计划/机场页打开航图
- 显示当前计划、航程、航点高度、落地机场全部跑道摘要与当前跑道两端、DH、盲降参数、烟花/鞘翅状态；
  机场页右上角 `< 1/3 >` 翻看不同跑道（只切换显示，不改计划）
- 检查单可勾选，但只保存在本次 EFB 会话

### 滚筒 / 倾斜转弯

本模组**不再提供**视角滚转与倾斜转弯，也不再内嵌 Do a Barrel Roll：

- 驾驶带 3D 模型的载具时，视角滚转由**飞机模组**自己实现；
- 想要桶滚 / 滚筒视角的玩家，可以单独安装
  [Do a Barrel Roll](https://github.com/enjarai/do-a-barrel-roll)（GPL-3.0）。
  本模组不依赖它、不读取它的配置，两者同时安装互不影响。

## 安装

1. 把 `mcoo-flight-simulator-26.18.1+mc26.2.jar` 放进 `mods/`。
2. 安装 HiOre **26.74.100+（HiOre 2.0）** 到 `mods/`；简单面板（含 FA 子标签）、硬核面板与
   模组中心都需要它，缺失时模组不会加载。
3. **删除**原来的 `airbus-callouts-*.jar`（本模组已经包含更完整的 Airbus 呼号，
   留着会两套一起响）。
4. **不要**再单独安装 FlightAssistant —— 它已经以 fork 形式合并进 jar，
   重复安装会出现重复类与 mixin 冲突。
5. 需要 Fabric Loader ≥ 0.19.2、Fabric API；YACL / architectury /
   fabric-language-kotlin 已在 `fabric.mod.json` 里声明为必需前置。
6. 可选：ModMenu（用于在模组列表里打开本模组的设置页）。
7. 可选：Fly Me to the Mcoo **≥ `26.37.69+26.2`**（客户端与服务端都要装，载具包放在服主
   服务端 `config/flymetothemcoo/packs/`）。它是**软依赖**：不装也能用基础 HUD；
   同时安装时 Fabric API 需 ≥ `0.161.0+26.2`（FMTM 的口径），HiOre 只在开它的机库时才需要。
8. 服务端统一导航数据（可选）：服务端安装
   `mcoo-flight-simulator-server-26.2.13+mc26.2.jar`，详见 `server/README.md`。

## 使用

- 打开设置：ModMenu 里点击本模组，或按默认键 `I`（可在面板里重绑）。同时安装
  Do a Barrel Roll 时注意：它默认的「切换启用状态」也是 `I`，两者会互相触发，把其中一个改键即可。
- **两套界面**，标题栏随时切换：
  - 标题栏按钮：**模组中心**（打开 HiOre 内置模组中心）、**硬核面板**、**完成**
  - **简洁**：HiOre 2.0 Vue AOT / Modern 面板，四个主标签（飞行辅助 / 高度呼号 / 按键 / 关于）；
    「飞行辅助」内含通用 / 失速 / 虚空 / 下沉 / 障碍 / 下滑 / 烟花 7 个 FA 子标签
  - HiOre 模组中心卡片显示中文两行简介，点击本模组卡片打开简单面板
  - **硬核**：飞机电门面板，所有模块平铺在同一块面板上，没有标签页/子层级
- 硬核面板的操作：
  - 开关：点击拨动
  - 旋钮（音量）：按住上下拖动
  - 迷你航图：在 `FLIGHT PLAN` 卡右侧的方形航图上按住拖动可平移视野；滚轮仍滚面板（不缩放地图）
  - 模块标签：`DISPLAYS` / `COMPUTERS` 的 4–5 字标签完整显示，不截断
  - 左上角的汉堡图标：直接打开 HiOre 跨模组切换抽屉
- FA 起飞阶段判定范围：起飞机场水平 **50 格**以内（物理起飞本身不限位置）
  - 面板放不下时：滚轮上下滚，或在空白处按住上下拖动
  - 快捷键绑定位在面板最下方，向下拖动即可看到；点击后按新键，Esc 取消
- 打开菜单的自定义键可再次按下关闭菜单，Esc 仍然可用
- 快捷键为单键绑定：点击后按一个新键即可，Esc 取消
- 盲降开关默认绑定小键盘 `1`（KP1），可在快捷键区改键
- FA 的「手动接管全局（长按）」默认**不绑定**（26.14.3 起）：左 Alt 让给飞机模组的自由视角。
  想保留这个功能就在快捷键区给它改绑一个不与飞机模组冲突的键。
- 硬核面板分区（全部平铺、无子页面）：
  - `CALL OUTS` / `FLIGHT DIRECTOR`：呼号与 FA 总开关
  - `AUTOFLIGHT`：飞行指引 / 自动油门 / 自动驾驶电门；推力、垂直、水平三个三挡电门；
    推力模式为「进近 / 剖面 / 计划」，速度、巡航%、爬升%、下降%、俯仰、高度、航向、X/Z
    全部是填写式输入框（巡航% 是平飞推力，下降% 默认 60 且带失速保护，速度只用于进近速度模式）
  - `盲降`：自动驾驶右边的盲降开关，自动接通 AP/AT，按固定进近点位飞到决断高度后断开；进入捕获窗口会文字+提示音提醒
  - 硬核面板全部使用空客式自锁按钮：按下锁定并亮灯，再按熄灭；文字直接印在按钮面上
- `FLIGHT PLAN`：创建计划 / 编辑当前 / 保存 / 载入 / 清除（新计划体系，见下）；卡片右侧内嵌
  110×110 迷你航图，默认按当前计划自适应，在卡片正文内居中并随面板滚动，可拖动查看，
  无数据时显示「无航图数据」
  - `DISPLAYS`：每个 HUD 显示一个电门
  - `COMPUTERS`：每个计算器一个电门
- 硬核面板的「FlightAssistant 设置」入口现在跳到简单面板「飞行辅助 > 通用」；原来的「助手面板」入口已移除。
- 切换后的界面模式会写进配置，下次打开保持。

## 飞行计划与导航数据

旧的 FA 起飞/航路/到达/保存/载入体系已移除，改为自己的航图式计划：

- `创建计划`：打开网格航图，依次点击 **起飞机场 → 可选若干导航点 → 落地机场**
  - 26.14.0 起，点落地机场时会自动选**近端**，并把该端在导航数据里绑定的进近导航点追加为计划
    最后一个航点，不用再手动多选最后一点；状态栏会显示选了哪一端、加了哪个点。
  - 26.14.2 起，「近端」按**航线**判断：如果最后手动导航点绑定了某个端优先选那个端，否则取离它
    最近的跑道端；没有选过导航点则按起飞机场位置；不再看你当前站在哪里。
  - 26.16.0 起，多跑道机场的**所有跑道端**都参与；状态栏显示「跑道名 · 端名」。落地机场选定后
    可点「选择落地端」循环切换，选中的端会显式保存到计划（`arrivalRunwayId / arrivalEndId`），
    并同步替换自动追加的近端进近点；不显式选择时按上面的规则自动选。
  - 已经手动选过同一个点不会重复；「撤销」取消落地机场时会把刚自动加的点一起移除。
  - 机场没有跑道端、某端没绑定进近点、或绑定的导航点已不存在时，保持原来的手动选最后航点流程，
    状态栏会给出提示。
- `高度剖面`：航图底部按钮打开航线高度剖面，查看航点高度和机场标高
- 不选导航点直接落地时，最后进近目标默认在机场上方 60 格，不会贴着地面飞
- `编辑当前`：用当前计划重新打开航图
- `保存`：把当前计划保存到 `config/elytra_flight_simulator/plans/*.json`；
  同名但航线不同的计划会自动加 `(2)`、`(3)`，不会再互相覆盖
- `载入`：选择已保存的计划，可「载入选中」或两次确认后「删除选中」
- `清除`：清空当前计划，并清空 FA 内部计划

导航数据文件：

```text
config/elytra_flight_simulator/navdata.json
```

格式示例见 `docs/navdata.example.json`。服务端装伴随模组时，客户端优先使用服务端
下发的数据；没有服务端数据时回退到这份本地文件。

26.14.0 / 26.16.0 的数据模型：

- **机场**：`approachSpeed`（进近速度，m/s，0..100；缺省或 `<=0` 视为 15，只有进近段使用）。
- **机场坐标**：`x / z` 是机场参考点（地图标记、计划落点、FA 最终修正点），不再要求是跑道中点。
- **跑道**：`runways[]` 可为 0..N 条；每条有稳定 `id`、可选 `name`、`glideslope`（仅记录，
  盲降几何固定 3°）、`decisionHeight`、两个 `ends`。航向 0..359 任意角度，不再吸附轴向。
- **跑道端**：`id`、`name`、门槛 `x/z/elevation`、`heading`、`approachNavaid`（可选，已存在的
  导航点 ID）。航图选落地机场时用它自动补最后航点；它不参与盲降几何。
- **导航点**：只有 `id / name / x / z / altitude`（绝对 Y），**不再有速度字段**。
- 旧文件里的 `navaid.speed` 会被忽略，缺少 `approachSpeed` / `approachNavaid` 也能正常加载；
  旧单跑道 `runway` 会迁移成一条跑道；26.16.0 编辑器保存只写 `runways`、不写旧 `runway` 镜像
  （旧客户端需升级到 26.16.0+ 才能读新文件里的跑道）。

### 地形图（可选）

航图可以叠加从世界存档离线生成的高程着色图 + 10 格等高线：

```text
config/elytra_flight_simulator/terrain/
├─ index.json
├─ jxs.png
└─ csd.png
```

生成工具在：

```text
E:\Harness\Mcoo-Flight-Simulator\tools\terrain-generator\dist\地形地图生成器\地形地图生成器.exe
```

在服务器存档上运行一次：

```text
地形地图生成器.exe ^
  --save "C:\服务器\world" ^
  --navdata "C:\服务器\config\elytra_flight_simulator\navdata.json" ^
  --out "C:\服务器\config\elytra_flight_simulator\terrain" ^
  --radius 512 ^
  --step 2
```

服务器装新版 companion 后，会自动把 `terrain/index.json` 和所有 PNG 下发给玩家；
客户端缓存到：

```text
config/elytra_flight_simulator/terrain/server/
```

客户端优先使用服务端地形；服务端没有地形时，回退到本地 `terrain/` 文件夹。
仍可把整个 `terrain` 文件夹打包给玩家作为离线备份。打开航图后右上角显示
「地形已加载」即成功。

- 服务端每次 JOIN / `/reload` 时下发；断线后清除 server 缓存，避免污染单机
- 地形包越大，进服首次同步越久；当前单文件上限 8 MB，整包上限 48 MB
- 每个机场默认生成半径 512 格，`--step` 控制精度/耗时
- 透明区域表示存档里没有可用区块
- 详见 `E:\Harness\Mcoo-Flight-Simulator\tools\terrain-generator\README.md`

计划保存后仍会转换成 FA 的 `FlightPlan`，继续驱动 FA 自动驾驶/HUD，但不再暴露
FA 原来的 FMS 页面。

机场可以带 0..N 条跑道/盲降数据（26.16.0）；每条跑道两个入口端、任意航向：

```json
{
  "id": "ZSSS", "name": "虹桥", "x": 0, "z": -100, "elevation": 64,
  "runways": [
    {
      "id": "R1", "name": "18/36", "glideslope": 3.0, "decisionHeight": 8,
      "ends": [
        { "id": "E1", "name": "南端", "x": 0, "z": 0, "elevation": 64, "heading": 0 },
        { "id": "E2", "name": "北端", "x": 0, "z": -200, "elevation": 64, "heading": 180 }
      ]
    },
    {
      "id": "R2", "name": "斜向 04/22", "glideslope": 4.5, "decisionHeight": 20,
      "ends": [
        { "id": "E1", "name": "04", "x": 100, "z": 0, "elevation": 64, "heading": 45 },
        { "id": "E2", "name": "22", "x": 400, "z": -300, "elevation": 64, "heading": 225 }
      ]
    }
  ]
}
```

- 每条跑道的 `ends` 恰好两个（编辑器强制校验；客户端对旧文件里 0/1 个端仍可容错）
- `heading` 是飞向该入口的进近航向（罗盘：0=北、90=东、180=南、270=西），支持任意 0..359°，
  不再吸附到 0/90/180/270；省略时由两端坐标推导
- 机场 `x/z` 是机场参考点，用于地图标记、计划落点和 FA 最终修正点，不再要求是某条跑道中点
- 盲降选端：计划显式落地端 → 最后进近点绑定的端 → 离你最近、最对齐的一端
- 航图上会画出每条跑道线，并把每端的外/内进近点显示成只读十字参考点（标签带跑道名与端名，
  如「斜向 04/22 04 外」）；落地机场的选中端高亮，取消选择后不再画进近参考线
- 每端固定生成入口前 400 格外指点、100 格内指点，入口穿越高度 5 格；下滑道固定 3°
- 没有 `runways` 时用“最后一个导航点 → 落地机场”的航向推算，决断高度 10
- 旧的单条 `runway` 文件仍兼容（迁移为一条跑道）；旧客户端只认 `runway`，新文件不再写镜像

## 配置

文件：`config/elytra_flight_simulator.json`

| 字段 | 默认 | 说明 |
|---|---|---|
| `enabled` | `true` | 高度呼号总开关 |
| `volume` | `1.0` | 呼号音量 0–1 |
| `descendingOnly` | `true` | 只在下降时播报 |
| `startupSilenceMs` | `3000` | 开始滑翔后的静音时长 |
| `airbusAlertSounds` | `true` | 用 Airbus 音效替换 FA 的失速 / PULL UP |
| `uiMode` | `simple` | 界面模式：`simple` / `hardcore` |
| `callouts` | 全 `true` | 每个高度（"100"…"5"）的单独开关 |

FlightAssistant 的设置仍写入它自己的配置文件（本模组通过反射调用它的配置 API，
不会破坏原配置结构）。

## 默认值

首次启动（`config/` 下没有对应文件时）会自动写入一套默认配置：

- `elytra_flight_simulator.json`（本模组）
- `elytra_flight_simulator/navdata.json`（机场/导航点，默认空）
- `flightassistant/global.json5`、`displays.json5`、`safety.json5`

已经存在的配置不会被覆盖。快捷键也只在按键**仍是原版默认值**时才套用，
所以已有自定义键位的玩家不会被重置。

## 与 FlightAssistant 的分工

| 功能 | 归属 |
|---|---|
| 高度呼号 100/50/40/30/20/10/5 | 本模组 |
| 失速 / PULL UP 的**检测与显示** | FlightAssistant |
| 失速 / PULL UP 的**音色** | 本模组（Airbus 采样） |
| terrain / sink rate / 自动驾驶 | FlightAssistant |
| 飞行计划选择/航图/保存载入 | 本模组（内部转换成 FA FlightPlan 供自动驾驶使用） |
| HUD 飞机遥测 / 载具状态 / 控制（API 1.2） | 本模组（读取 Fly Me to the Mcoo 公开 API，喂给 FA 仪表并回写控制） |

## 与 Fly Me to the Mcoo 的配合

- **软依赖**：不写进 `depends`，只在 `suggests` 声明 `>=26.37.69+26.2`；未安装时功能完全不受影响。
- **只用公开 API**：`FlyMeApi` 的 `currentVehicleAttitude()` / `currentVehicleFlightParams()` /
  `currentVehicleStatus()` / `setVehicleHudPanelVisible()` 与 `FlightSimControlProvider`；
  不反射、不读取其内部缓存、不改它的配置。
- **不改服务端、不改协议**：完全数据只读取客户端已经收到的遥测；控制走平台公开 sink。
- **自动切换**：上机 → 完全数据；下机 / 收纳 / 断线 / FMTM 旧版（无 API 1.2）→ 基础数据。
  日志会输出 `FMTM telemetry active/inactive`、`FMTM vehicle control active/released` 便于排查。
- **相机 Roll**：第一人称由 FMTM 的「载具视角姿态同步」（默认开）写入相机矩阵；
  第三人称默认水平（防眩晕），可在 FMTM 机库「摄像机高级设置」开启横滚跟随。

## 许可

- 本项目整体：**GPL-3.0-only**（见 `LICENSE`，全文也随 jar 分发在 `licenses/GPL-3.0.txt`）。
- 音频素材：Airbus/Elytra Callouts 2.7.0，作者 mali，MIT。
- 合并的 FlightAssistant Continued 3.2.0 fork：LGPL-3.0-only（`licenses/LGPL-3.0.txt`），
  完整源码在 `vendor/flightassistant/`。

> FlightAssistant 自 26.9.0 起以 fork 形式扁平并入本模组 jar，不再是嵌套 jar。
> 再分发时按 GPL-3.0 提供本项目源码、按 LGPL-3.0 提供 fork 源码并保留第三方声明；
> 详见 `NOTICE.md` 与 `vendor/flightassistant/FORK.md`。

---

## 当前开发分支：HiOre 2.0 UI

简单面板（含 FA 子标签）使用 HiOre 2.0 的 **Vue 3 SFC AOT**（`src/main/vue/SimplePanel.vue`），
构建期编译为纯 Java 场景类；硬核面板也由 `HiOreScreen` 托管（自定义 `OreInteractive`
控件保留原飞机电门风格）。发布 jar 内没有 Vue/JS 运行时。

构建依赖：

```text
libs/hiore2.0-26.74.100+26.2.jar
libs/yet_another_config_lib_v3-3.9.6+26.2-fabric.jar
libs/flymetothemcoo-api-26.37.69+26.2.jar   # compileOnly；FMTM Release 附件
vendor/flightassistant/artifact/flightassistant-fabric-3.2.0+mc26.2.jar
```

Vue AOT 插件从 `libs/hiore-maven/` 解析；首次构建需要 Node.js 24+，并运行一次
`gradle hioreInstallVueTools`（或提供 `.gradle/hiore-vue/node_modules`）。HiOre 2.0
运行时请从官方 Release 下载 26.74.100+26.2 放到 `libs/`。FlightAssistant fork 的源码与
构建产物随项目提供；重建 fork 的步骤见 `vendor/flightassistant/FORK.md`。

构建基线为 26.74.100（HiOre 2.0）；运行时最低要求同为 26.74.100。

运行时：

- HiOre 26.74.100+ 是简单面板（含 FA 子标签）、硬核面板与模组中心的必需前置
- 未安装 HiOre → 模组不会加载
- 模组中心可搜索/收藏，卡片简介来自 `fabric.mod.json` 的中文 `description`

HiOre 是独立的 LGPL-3.0-only 前置，不并入本模组 jar。
