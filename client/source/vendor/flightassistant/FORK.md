# FlightAssistant fork — Mcoo Flight Simulator

This directory is a fork of **FlightAssistant Continued 3.2.0**, used by
Mcoo Flight Simulator since **26.9.0**. FlightAssistant is no longer shipped as a
nested jar: its classes, resources and mixin config are flattened into the
Mcoo Flight Simulator jar.

## Upstream

| 项 | 值 |
|---|---|
| 仓库 | https://github.com/Henner4746/FlightAssistant |
| 提交 | `2de6419cf76e2bcf28c3ee726344d54d157b862a` |
| 标签 | `v3.2.0` |
| 许可 | LGPL-3.0-only（原样保留 `LICENSE`） |

## 本地改动

1. `settings.gradle.kts` / `stonecutter.gradle.kts`：只保留 `26.2-fabric` 目标，
   `stonecutter active "26.2-fabric"`。
2. `build.unobf.gradle.kts`：
   - Gradle 9.9 不会自动把 Stonecutter 预处理后的源码接进 source set，这里显式把
     `build/generated/stonecutter/main/{java,kotlin}` 指给 source set；
   - 给 `compileKotlin` 补上生成的 Java mixin 源码，恢复 Kotlin/Java 联合编译；
   - 给 `compileKotlin` / `compileJava` / `sourcesJar` 补 `stonecutterGenerate` 依赖。
3. `src/main/kotlin/ru/octol1ttle/flightassistant/config/FAConfig.kt`：
   - HUD 开关打开时不再按滑翔 / 鞘翅状态选择显示配置，直接返回 basic profile；
   - 新增 `basicDisplay`：姿态仪（地平线 + 俯仰梯度）、航向 / 速度 / 高度读数与三个标尺
     （速度带、高度带、航向刻度）、垂直速度、告警与状态；
   - `FAMcooMode.fullData` 为 true 时返回完整 `flying` profile（等 FMTM R10 后接入）。
4. `src/main/kotlin/ru/octol1ttle/flightassistant/FAMcooMode.kt`：新增数据模式开关，
   默认 false（基础数据模式）。
5. `src/main/resources/assets/flightassistant/lang/zh_cn.yml`：键位翻译块从旧的
   `key.flightassistant.*` 改为 `key.category.flightassistant.*`，补上 `main` 层，
   修复中文环境下键位名回退英文的问题。
6. `src/main/kotlin/ru/octol1ttle/flightassistant/config/FAConfigScreen.kt`：去掉三个
   按飞行状态的显示分类，只保留全局与警报/保护；`GlobalOptions` 字段改为 public，
   新增 `FAMcooConfigApi` 供主工程的 HiOre 设置页读写并保存配置。
7. **26.10.0 遥测注入（完全数据模式）**：
   - `FAMcooMode.kt`：新增 `FAMcooVehicleState`（位置 / 速度 / 姿态 / 坡度快照）、
     `FAMcooVehicleTelemetry`（由主工程实现的拉取接口）与 `FAMcooMode.sample()`；
     `fullData` 改为由采样结果自动派生（骑乘且遥测可用 = true），其它代码只读。
   - `impl/computer/data/AirDataComputer.kt`：完全数据模式下 `position` / `velocity` /
     `pitch` / `yaw` / 前向速度改读飞机遥测（俯仰转成 FA 的「抬头为正」约定；
     前向速度按机头方向投影，而不是相机视线）。
   - `impl/computer/data/HudDisplayDataComputer.kt`：完全数据模式下插值位置 / 速度取遥测值，
     `roll` 直接用飞机坡度（第三人称也能显示），并把飞机姿态写入 `ScreenSpace` 参考。
   - `api/util/ScreenSpace.kt`：新增 `updateReferenceAttitude(...)`；完全数据模式下俯仰梯度与
     航向刻度按飞机姿态投影，而不是相机朝向（基础模式保持原行为）。
   - 数据来源只经主工程的 `dev.betterelytra.integration.FmtmTelemetryBridge` 调用 Fly Me to
     the Mcoo 公开 API 1.0；FA fork 本身仍不依赖任何外部模组类。
8. **26.11.0 载具状态槽位（HUD 接管）**：
   - `FAMcooVehicleState` 新增 `statusAvailable` / `throttle` / `fuelRatio` / `healthRatio` /
     `lowFuelAlert` / `lowHealthAlert`；`FAMcooMode.sample()` 在无遥测时清空状态，
     新增 `hasVehicleStatus()` 与 `hidesNativeVehicleHud()`（后者还要求 HUD 开关为开，
     避免在 HUD 关闭时把平台唯一可见的载具 HUD 也隐藏）。
   - `ThrustComputer`：载具状态可用时，`推力` 读数改取 `throttle`（标签不变）。
   - `FireworkComputer`：载具状态可用时，`烟花数量` 消息改为 `燃料: X%`（标签改为燃料），
     且不再要求烟花是当前推力源；其它情况保持原逻辑。
   - `ElytraDurabilityDisplay`：载具状态可用时改为 `耐久` 标签 + `healthRatio` 百分比
     （`lowHealthAlert` 时用告警色），不再读取鞘翅；否则保持原鞘翅耐久显示。
   - 新增语言键 `short.flightassistant.vehicle_durability` 与
     `status.flightassistant.vehicle_fuel`（zh_cn / en_us / ru_ru）。
   - 未驾驶载具、或无载具状态数据时，一切显示与 26.10.0 完全一致（自动回退，含鞘翅 / 烟花识别）。
9. **26.12.0 载具飞行能力（D19/D20/D21）**：
   - `AirDataComputer.flying` 改为 `FAMcooMode.fullData`；新增 `fallFlying` 保留鞘翅滑翔判断。
     鞘翅只保留基础 HUD；告警、AP、AT、FD、计划航线只在载具模式生效。
   - `ElytraStatusComputer` 在载具模式直接停用自动开伞 / 水下收伞 / 鞘翅耐久；`AlertDisplay`
     只在载具模式显示，鞘翅 / 步行不再出告警。
   - 新增 `FAMcooControl`：把 `PitchComputer` / `HeadingComputer` / `ThrustComputer` 的目标
     换算成普通 `VehicleInputSink` 的四轴 PID（俯仰取反、航向取反、油门用 `engineTarget` 反馈）。
     对应 `renderTick` 在载具模式不再改玩家旋转 / 放烟花；AP/AT 断开或下机时 provider 返回 false。
   - 新增 `VehicleEnvelopeComputer` + `VehicleEnvelopeAlert`（超速 / 最高高度 / 发动机失效），
     失速改用 `VehicleFlightParams.stallSpeed`，GPWS 的 AGL 改用平台 terrain probe；
     包线缺失（NaN）时不猜阈值。
   - `ThrustComputer` / `FireworkComputer` / `ElytraDurabilityDisplay` 在载具模式使用
     `VehicleStatus` 的油门 / 燃料 / 耐久；无状态时隐藏对应槽位而不是回退到鞘翅 / 烟花。
   - `FAMcooVehicleState` 增加 AGL、包线、engineTarget / enginePower / powered / powerAvailable /
     gear / lights / autodrive 等字段；`FAMcooMode.isVehicleMode()` 供 Java 侧调用。
   - `AutoFlightComputer` 在非载具模式自动断开 AP/AT，避免把鞘翅状态带入下一次驾驶。
10. **26.12.1 验证修复**：
    - `ThrustComputer` 新增 `manualToga`：仅当 `setTarget` 由飞行员手动调用（TOGA 键 / 手动
      满推，`input == null` 且目标为 1.0）时置位；自动油门下发目标时清零。`reset()` 同步清零。
    - `FlightPlanComputer` 的 APPROACH / LANDING → GO_AROUND 判定从
      `computers.thrust.current == 1.0f` 改为 `computers.thrust.manualToga`。这样 AT 从低速
      把推力拉到 100% 不会被误判为复飞，只有飞行员主动 TOGA 才复飞。
    - `VehicleEnvelopeComputer`：平台的 `max_y` / `maxSpeed` 会钳制载具，原严格 `>` 永不触发。
      最高高度改为 `altitude >= maxAltitude`；超速改为 `speed >= maxSpeed - 0.5`（机头投影 /
      遥测取整余量）。失速与发动机失效不变。
11. **26.12.2 控制与面板修复**：
    - `FAMcooControl.pitchAxis`：目标俯仰夹在 `min(FAMcooVehicleState.maxPitch, 30°)`
      （载具包未声明 `maxPitch` 时用 30°）。俯仰回路由 `PIDController(0.06, 0.004, 0.02)`
      改为「比例 0.05 + 俯仰速率阻尼 0.35 + 0.15° 死区 + ±0.12/tick 指令限幅」。
      原因：FA 的垂直速度需求没有上限，旧实现会把机头推到平台 75° 上限，机翼失速后
      飞机“仰头下坠”，随后往复摆动（实测目标 85° / 实际 75° / 速度 3.7 m/s / 垂直 −9 m/s）。
      平台俯仰轴是角速度指令（满偏 = `PITCH_SPEED` 度/tick，biplane 为 4°/tick）。
    - `FAMcooControl.holdThrottle(target)` / `clearThrottleHold()`：新增临时引擎目标，
      `throttleAxis` 优先用它（用于盲降决断高度按落地机场 `landingThrust` 配平后再断开）；
      `reset()` 与载具切换时清空。
    - 语言文件 `zh_cn` / `en_us` / `ru_ru` 补 `flightassistant:vehicle_envelope`
      （中文「载具包线计算器」，英文 `Envelope computer`），修复硬核面板显示原始翻译键。

12. **26.12.3 HUD / 键位收尾**：
    - `AltitudeDisplay`：目标高度读数从 `HudFrame.top - 9`（与模式条同排、被第 4 槽溢出文字压住）
      改到 `maxOf(2, HudFrame.top - 21)`，即模式条上方一行。
    - `ThrustComputer.handleQuery`：基础（步行 / 鞘翅）模式不再输出「推力」状态行；载具模式不变。
    - `FAConfig.basicDisplay.showElytraDurability` 改为 `true`：未乘车穿鞘翅时常显「鞘翅剩余
      时长」，未穿不显，上车由载具耐久覆盖。
    - `FAKeyMappings`：移除四个手动推力键（`set_idle` / `decrease_thrust` /
      `increase_thrust` / `set_toga`）与 `thrust` 键位分类，`isHoldingThrust()` 恒 `false`。
      原因：载具推力由 AT 或平台原生油门负责，鞘翅没有可指令的推力；这几个键在载具模式下实际
      无法改变引擎目标。副作用：手动 TOGA 触发的复飞判定暂时不可达（代码保留）。
    - 客户端配套：删除 `ThrustStepController`、`KEY_DEFAULTS` 的四条推力键、简单面板的
      「FA 总开关 ↔ 减推力」换位逻辑；硬核面板只列 `flightassistant` 命名空间模块。
13. **26.13.1 自动油门按阶段分工**：
    - `AutoFlightComputer`：新增 `climbThrust` / `cruiseThrust` / `descendThrust`（0..1），由主工程
      硬核面板的爬升% / 巡航% / 下降% 写入；默认 1.0 / 0.9 / 0.3。
    - `FlightPlanComputer.getThrustMode()`：起飞 / 爬升 / 巡航 / 下降 / 落地 / 复飞都用常量推力
      （不再用统一空速目标）；只有 APPROACH 用 `SpeedThrustMode`，目标取最后一个航点的速度。
    - `FlightPlanComputer.updateFlightPhase()`：最后一个航点（MFS 自动补的机场前合成点）成为当前
      目标时直接进入 APPROACH，即使它的高度等于巡航高度（否则这种计划的末段会永远停在 CRUISE）。
    - `SpeedThrustMode`：只在 APPROACH 生效；其它阶段按当前垂直模式选爬升 / 巡航 / 下降推力。
      进近目标夹到 `stallSpeed × 1.2` 以上，速度环加 ±0.8 m/s 死区与 ±0.08/tick 推力限幅，并用
      水平速度（XZ）而不是 3D 速度，避免与下降 / 爬升耦合。
    - `FAMcooControl.throttleAxis`：引擎目标环改为低增益 + 死区 + 积分限幅 + ±0.45 轴限幅，
      修复巡航时 `engineTarget` 在 0.2↔1.0 之间来回大起大落。
    - 语言文件补 `mode.flightassistant.thrust.cruise`（中 / 英 / 俄）。
14. **26.14.0 未改 fork**：进近速度来源从「最后导航点的 `speed`」改为「落地机场的
    `approachSpeed`」，由主工程 `FlightPlanAdapter` 写入机场前合成航点的 `speed` 字段，
    FA 的 `SpeedThrustMode` / 阶段机 / ILS 几何全部不变；`EnrouteWaypoint.speed` 仍保留，
    普通航点传 0。本轮没有重建 FA artifact。
15. **26.14.1 下降推力保护**：
    - `AutoFlightComputer`：`descendThrust` 默认 0.3 → **0.6**；新增 `referenceSpeedMps`，在
      CLIMB / CRUISE 阶段记录水平速度峰值，`!data.flying` 与 `reset()` 时清零。
    - 新增 `DescentThrustMode`（`modes/BuiltInThrustModes.kt`）：下降段速度低于下限时按缺口补
      推力（下限 = `stallSpeed × 1.2`，未声明失速时 = 参考速度 × 0.65；参考值 < 3 m/s 不启用），
      正常速度仍输出设定推力。`SpeedThrustMode.phaseThrust` 的 DESCEND 分支与
      `VerticalProfileThrustMode` 的下降分支共用同一保护。
    - `FlightPlanComputer.getThrustMode()`：DESCEND 改用 `DescentThrustMode`；阶段机、APPROACH
      速度保持、LANDING 推力、ILS 几何不变。
    - 重新构建并更新 `artifact/`（1,249,236 B）；主工程 26.14.1 并入。
16. **26.14.3 载具自由视角兼容**：
    - `FAKeyMappings`：「手动接管全局」默认键从 **左 Alt** 改为**未绑定**（`InputConstants.UNKNOWN`）。
      左 Alt 是 Fly Me to the Mcoo 自由视角的默认键，两个功能抢同一个键会让玩家一按住视角就掉 AP。
      需要手动接管的玩家仍可自己改绑一个不与平台冲突的键。
    - `FAKeyMappings.isHoldingGlobalAutomationOverride()`：新增，替代三处直接读
      `globalAutomationOverride.isDown`。载具模式下（`FAMcooMode.fullData`）该键仍绑在左 Alt 时
      不视为手动接管（老存档 / 老 `options.txt` 里已经写入左 Alt 的情况同样生效）；改绑到其它键时
      照常工作。`AutoFlightComputer` / `AirDataComputer.automationsAllowed` /
      `AutomationModesDisplay`（推力与俯仰模式行）全部改走这个方法。
    - `AutoFlightComputer` 的 `EntityTurnEvents` 俯仰 / 航向阻力：载具模式下直接跳过。载具里视角
      由平台的自由视角驱动、飞机由控制 provider 驱动，转头不是「飞行员抢操纵」，旧逻辑会先把视角
      锁住、转够 20°/40° 后断开 AP（`alert = true`）。
    - 重新构建并更新 `artifact/`（1,249,438 B）；主工程 26.14.3 并入。
17. **26.15.3 进近推力平滑**：
    - `AutoFlightComputer`：新增进近速度保持状态与 `updateApproachSpeedHold()`。速度环改为推力
      空间 I+D：`T = 引擎目标²`，`dT/dt = k_i·(目标速度 − 水平速度) − k_d·速度变化率`；
      `k_i = 0.35² / k_t`、`k_d = (2·1.0·0.35 − 0.12) / k_t`，`k_t` 取 FMTM 公开
      `VehicleFlightParams.engineSpeed()` × 500（缺失时回退 50）；速度变化率按 10 Hz 遥测
      计算并低通；死区 0.2 m/s；引擎目标命令限速 0.015/tick（0.3/s）；进场初始推力用
      `0.12 × 目标速度 / k_t`（接近目标速度时用当前推力）；非进近 / 关 AT / 不飞行 / reset 时清空。
    - `FAMcooControl`：引擎目标跟踪死区 0.02 → 0.002（低引擎目标进近时精度需求；其余增益/限幅不变）。
    - `FAMcooVehicleState`：新增 `engineSpeed`（主工程从 FMTM 公开 API 1.2 的 `VehicleFlightParams` 写入）。
    - `SpeedThrustMode`：进近段不再直接按误差累加引擎目标，改为调用上述闭环；其它阶段逻辑不变。
    - 重新构建并更新 `artifact/flightassistant-fabric-3.2.0+mc26.2.jar`；主工程 26.15.3 并入。
18. **26.15.4 AP/AT 地面接通门禁**：
    - `AutoFlightComputer`：新增 `canEngageAutomation()`（`FAMcooMode.fullData && !FAMcooMode.vehicleState.onGround`）。
      `setAutoThrust(true)` / `setAutoPilot(true)` 在当前为关闭状态且条件不满足时直接返回（保持关闭，
      不设置断开告警）；`false`（断开）始终受理；已接通的 AP/AT 不因落地被强制断开。
      这样硬核面板、FA 自带 `AutoFlightScreen` 以及任何调用方都走同一门禁。
    - 主工程 `HardcorePanelScreen.buildAutoflight()`：自动油门 / 自动驾驶开关在 `true` 方向先检查
      `PilotView.inVehicle()` / `PilotView.onGround()`，不满足时 toast「离地后才能接通自动油门 /
      自动驾驶」并保持关闭（只是反馈，规则仍由 FA 核心 setter 保证）。
    - 重新构建并更新 `artifact/flightassistant-fabric-3.2.0+mc26.2.jar`；主工程 26.15.4 并入。

## 构建

需要 Java 25（`java-runtime-epsilon` 即可）和 Gradle 9.9.x：

```powershell
$env:JAVA_HOME = "C:\Users\Lenovo\AppData\Roaming\.minecraft\runtime\java-runtime-epsilon"
$env:Path = "$env:JAVA_HOME\bin;E:\Harness\_tools\gradle-9.9.1\bin;" + $env:Path
cd client\vendor\flightassistant
gradle.bat :26.2-fabric:build --no-daemon --console=plain
```

产物：`versions/26.2-fabric/build/libs/flightassistant-fabric-3.2.0+mc26.2.jar`。
发布用的副本已放在 `artifact/`，主工程 `client/build.gradle` 直接把这个 jar 的类
合并进 Mcoo Flight Simulator 的单 jar。

## 许可

本 fork 仍是 **LGPL-3.0-only**。分发 Mcoo Flight Simulator 时：

- 保留 `LICENSE`（LGPL-3.0 全文）与上游署名；
- 随发布提供本目录的完整源码（含上述改动）；
- 允许替换本库：用自行编译的 `flightassistant-fabric-3.2.0+mc26.2.jar`
  覆盖 `artifact/` 后重新构建主工程即可。
