# 任务：给模组加 PAPI 客户端渲染

> 可直接作为任务说明使用。详细技术背景见 `docs/PAPI-RENDER-HANDOFF.md`。

## 目标

让装了本模组的玩家，看到的 PAPI 灯颜色是**按自己的位置**算出来的（像真实 PAPI），
而不是看服务器统一状态。没装模组的玩家由数据包继续提供近似效果。

## 前置事实（灯光项目数据包已实现，模组直接依赖这些约定）

一盏 `PAPI灯` = 1 个灯体 + 4 个灯头，全是 `minecraft:block_display`：

| 部件 | block_state | 说明 |
|---|---|---|
| 灯体 | `minecraft:void_air` | 金属外壳，静态，不用管 |
| 灯头 ×4 | `minecraft:light[level=8]` 或 `minecraft:cave_air` | 服务端会切，模组要按玩家覆盖 |

- 灯头 `transformation.scale` = `[1.6667, 1, 1.6667]`（以此识别灯头）
- `transformation.left_rotation` = 朝向四元数（模型局部 -Z 为灯面）
- 灯罩中心 = 实体 y + **1.5** 格；灯罩 **0.75 × 0.75** 格
- **实体 Tags 不同步到客户端，不能用 tag 识别**

## 实现要求

1. **Hook**：mixin 到 `net.minecraft.world.entity.Display$BlockDisplay` 的 **私有方法 `getBlockState()`**，
   在 RETURN 处按本地玩家角度返回 `light[8]`（白）或 `cave_air`（红）。
   （26.2 是 render-state 架构，不要自己画 VertexConsumer。）
2. **识别**：block_state 是 light[8] 或 cave_air，且 `transformation` 的 scale ≈ 1.6667。
3. **计算**：

   ```
   eye   = Minecraft.getInstance().player.getEyePosition()
   d     = eye - display.position()
   把 d 用 left_rotation 的逆旋转到灯局部坐标 local
   forward = -local.z            // 玩家在灯正面时为正
   height  = eye.y - (display.y + 1.5)
   angle   = toDegrees(atan2(height, forward))
   ```

4. **阈值**（四个灯头不同，按沿灯排方向的顺序）：

   | 灯头 | 阈值 |
   |---|---|
   | i0 | 6.2° |
   | i1 | 4.6° |
   | i2 | 1.4° |
   | i3 | -0.2° |

   `angle > 阈值` → 白，否则红。

   灯头序号可以由它相对灯体中心的位置推出来（沿灯排方向排序）。

5. **正面判定**：`forward <= 0`（玩家在灯背面）时不改颜色，保持原 block_state。
6. **配置开关**：`clientPapi`（默认 true），关掉则完全交给服务端。

## 验收标准

1. 装模组+资源包，站在灯正面 ≥10 格、3° 高度 → 看到 **2 白 2 红**
2. 抬到 7° → 4 白；1° → 3 红 1 白；0° → 4 红
3. 两个玩家在不同高度 → 各自看到不同组合
4. 绕到灯背面 → 颜色不变
5. 不装模组 → 仍是服务端的近似效果
6. `./gradlew build` 通过，产出 `mcoo-flight-simulator-*.jar`

## 构建环境

- Minecraft 26.2 / Fabric Loader 0.19.3 / Java 25
- 本仓库已有 loom 配置，直接在项目根目录构建
- 若缺 `gradlew`，先用 `gradle wrapper` 生成（需要 Gradle 与 loom 1.19.4 匹配的版本）
