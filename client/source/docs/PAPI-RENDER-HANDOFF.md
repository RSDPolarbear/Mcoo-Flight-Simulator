# PAPI 客户端渲染 · 交接文档

> 由灯光项目（Mcoo-Lights-addition）提交给飞行模拟模组（Mcoo Flight Simulator）的对接说明。
> 写入时间：2026-12-06

## 1. 目标

PAPI 灯目前由**服务端数据包**按"最近玩家"切换红/白。这有两个固有限制：

- 全局状态：多人时所有人看到同一个颜色
- 近处需要冻结（10 格门限），否则玩家一跳就全白

如果客户端装了飞行模拟模组，就改由**客户端按本地玩家**算颜色并渲染，服务端状态只给未装模组的玩家看。

## 2. 数据包侧现状（模组需要识别的信号）

一盏 `PAPI灯` 由 1 个灯体 + 4 个灯头组成，全部是 `minecraft:block_display` 实体：

| 部件 | block_state | 说明 |
|---|---|---|
| 灯体 | `minecraft:void_air` | 金属外壳，静态 |
| 灯头 ×4 | `minecraft:light[level=8]`（白）或 `minecraft:cave_air`（红） | 会被服务端每 5 tick 切换 |

同步到客户端、可用于识别的字段：

- `block_state`：`light{level:"8"}` 或 `cave_air`（**当前颜色**）
- `transformation`：`scale:[1.6667,1,1.6667]`，`left_rotation` 为朝向四元数
- 位置：4 个灯头沿灯面方向排成一行，间距 1.1667 格
- **注意：实体 Tags 不同步到客户端**，不能用 tag 识别

几何约定（模组渲染时用）：

- 灯座方块角 = 实体坐标；灯罩中心 = 实体 y + **1.5** 格
- 灯罩尺寸：**0.75 × 0.75** 格（世界尺寸，已含 1.6667 缩放）
- 灯头朝向：模型局部 **-Z** 为灯面法线
- 整灯尺寸：5 格宽 × 2 格高

## 3. 模组侧实现方案（推荐）

**不画自定义几何**，而是**在渲染时把灯头的 block_state 换成正确颜色**，让原版 block_display 渲染流程完成剩余工作。

```java
// 伪代码
BlockState real = display.getBlockState();          // light[8] 或 cave_air
if (!isPapiHead(display, real)) return real;        // scale≈1.6667 且是这两种状态之一

Vec3 eye = Minecraft.getInstance().player.getEyePosition();
double height = eye.y - (display.getY() + 1.5);

// 把"玩家 - 灯"向量旋转到灯的局部坐标系
Vec3 d = eye.subtract(display.position());
Quaternionf q = display.renderState().transformation().getLeftRotation(); // 见 §4
Vec3 local = inverseRotate(q, d);

double forward = -local.z;      // 灯面朝 -Z，玩家在正面时为正
double dist    = forward;

double angle = Math.toDegrees(Math.atan2(height, dist));
BlockState want = (forward > 0.5 && angle > threshold) ? WHITE : RED;
// threshold 按 4 个灯头不同（见 §5）
return want;
```

**Hook 点（26.2）**

- 包：`net.minecraft.client.renderer.entity.DisplayRenderer$BlockDisplayRenderer`
- 方法：`extractRenderState(Display, DisplayEntityRenderState, float)`
- 该方法的产物 `BlockDisplayEntityRenderState.blockModel` 决定最终模型
- 最省事的做法：mixin `Display$BlockDisplay.getBlockState()`（**私有**方法，mixin 可注入），按玩家角度返回 `light[8]` / `cave_air`

`getBlockState()` 在 `net.minecraft.world.entity.Display$BlockDisplay` 里是 `private`，javap 已确认；渲染状态更新时会调用它。

## 4. 已核对的 26.2 API 事实（用 `lib-096.jar` javap 验证）

| 名称 | 位置 | 备注 |
|---|---|---|
| `Display$BlockDisplay` | `net.minecraft.world.entity.Display$BlockDisplay` | `private BlockState getBlockState()`、`public BlockDisplay$BlockRenderState blockRenderState()` |
| `Display.renderState()` | `net.minecraft.world.entity.Display` | 返回 `Display$RenderState` |
| `Transformation` | `com.mojang.math.Transformation` | 注意不在 `net.minecraft.util` |
| `BlockDisplayRenderer` | `net.minecraft.client.renderer.entity.DisplayRenderer$BlockDisplayRenderer` | `extractRenderState(...)`、字段 `blockModelResolver` |
| `BlockDisplayEntityRenderState` | `net.minecraft.client.renderer.entity.state.BlockDisplayEntityRenderState` | 字段 `blockModel` |
| 渲染提交 | `SubmitNodeCollector` | 26.2 的新渲染架构，尽量不要自己画几何 |

> 26.2 的渲染已改成"render state + submit"模式，直接画 `VertexConsumer` 的旧写法不再适用；这也是推荐"换 block_state"而不是"自己画四边形"的原因。

## 5. 阈值（与数据包一致）

下滑角 3°，四个灯头（`i0..i3`，沿灯排方向）：

| 灯头 | 阈值 | 含义 |
|---|---|---|
| i0 | 6.2° | 最高，最后变白 |
| i1 | 4.6° | |
| i2 | 1.4° | |
| i3 | -0.2° | 最低，最先变白 |

判定：`angle > threshold` → 白，否则红。

数据包里的实现用 `tan²` 常数（1180/647/60/1）避免开方，模组直接用 `atan2` 即可。

加 ±10% 迟滞是可选的（模组里每帧重算，本来就不抖，可以不加）。

## 6. 与服务端的配合

- 服务端数据包**不需要改**，继续给未装模组的玩家提供近似效果
- 装了模组的客户端会用自己的颜色覆盖，因此需要**屏蔽原渲染**——如果采用"换 block_state"方案，天然就是覆盖，不需要额外屏蔽
- 建议在模组配置里加开关：`客户端 PAPI 渲染`（默认开），关掉就回到看服务端颜色

## 7. 测试清单

1. 装模组 + 资源包，放一盏 `PAPI灯`（自动朝玩家）
2. 站在正面 ≥10 格、3° 高度 → 应看到 2 白 2 红
3. 抬高到 7° → 4 白；降到 1° → 3 红 1 白；0° → 4 红
4. 绕到灯背面 → 颜色不应变化（模组可保持最后一次判定）
5. 两个玩家在不同高度 → 各自看到不同组合（这是模组方案的核心收益）
6. 卸载模组 → 回到服务端近似效果

## 8. 本机未能编译的说明

这台机器上：

- 项目没有 `gradlew`（wrapper 缺失）
- 默认 `java` 是 18（项目要求 25，`.minecraft/runtime/java-runtime-epsilon` 是 25 ✅）
- `~/.gradle/wrapper/dists` 只有 gradle 8.1.1，而 loom 1.19.4 需要更新的 Gradle

所以本次**没有把 Java 代码写进 `src/`**（避免提交未编译验证的代码），只留了这份实现说明。等确认构建命令后可直接按 §3 落地，预计 150~250 行。
