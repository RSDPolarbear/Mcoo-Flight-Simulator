> **实现备注**：Minecraft 26.2 的 Java API 通过 `Blocks.CONCRETE.white()` / `Blocks.CONCRETE.red()` 取得混凝土方块；NBT/block_state 显示仍是 `minecraft:white_concrete` / `minecraft:red_concrete`。本项目已按此适配。

# PAPI 灯头识别契约变更（Mcoo-Lights-Addition 26.8.0）

> 交接对象：**Mcoo Flight Simulator**（`E:\Harness\Mcoo-Flight-Simulator`）
> 发出方：Mcoo-Lights-Addition 26.8.0
> 性质：**破坏性契约变更**（识别用的 `block_state` 与 `scale` 都换了）
> 需要改的文件：`client/src/main/java/dev/betterelytra/mixin/PapiDisplayMixin.java`（唯一一处）
> 建议模组版本：`26.3.13` → **`26.4.0`**（按本项目「功能更新加第二位」规则）

---

## 1. 为什么改

灯光项目 26.8.0 把 PAPI 也改成了**纯原版方块**，目标是整个灯光包不再依赖专用资源包。
原来灯头用 `light[level=8]`（白）/ `cave_air`（红）当"颜色载体"，这两个方块的外观完全来自资源包里的自定义模型；
现在改成 `white_concrete` / `red_concrete`，外观由原版方块自带。

## 2. 新旧契约对照

| 项 | 旧（≤ 26.7.0） | **新（26.8.0）** |
| :--- | :--- | :--- |
| 白色灯头 `block_state` | `minecraft:light[level=8]` | **`minecraft:white_concrete`** |
| 红色灯头 `block_state` | `minecraft:cave_air` | **`minecraft:red_concrete`** |
| 灯头 `transformation.scale` | `[1.6667, 1.0, 1.6667]` | **[0.6, 0.6, 0.075]** |
| 灯头世界尺寸 | 0.6 × 0.6 × 0.075（靠模型内部比例 + 1.6667 缩放凑出） | 0.6 × 0.6 × 0.075（直接由 scale 决定） |
| 灯罩中心 = 实体 y + | 1.5 | **1.5（不变）** |
| 灯头朝向 | `left_rotation` 四元数 | **不变** |
| 灯头沿灯面方向偏移 | 0 | **-0.06 格**（沿局部 −Z 前移，让灯面从面板里凸出来；对角度计算无影响） |
| 四灯头间距 / i0..i3 顺序 | 1.1667 格、localX 升序 | **不变** |
| 阈值 | 6.2 / 4.6 / 1.4 / -0.2 度 | **不变** |
| 灯体 | `void_air` + 资源包模型 | `gray_concrete` 7 件（底座/立柱/横梁/4 面板），**不参与识别** |

> 灯头实体仍然只有 4 个、仍是 `block_display`、Tags 仍然不同步到客户端。

## 3. 需要改的代码（逐段）

文件：`client/src/main/java/dev/betterelytra/mixin/PapiDisplayMixin.java`

### 3.1 常量

```java
// 旧
private static final float PAPI_SCALE = 1.6667f;
private static final float PAPI_SCALE_EPSILON = 0.06f;
private static final BlockState WHITE = Blocks.LIGHT.defaultBlockState()
        .setValue(LightBlock.LEVEL, 8);
private static final BlockState RED = Blocks.CAVE_AIR.defaultBlockState();

// 新
private static final float PAPI_SCALE_X = 0.6f;
private static final float PAPI_SCALE_Y = 0.6f;
private static final float PAPI_SCALE_Z = 0.075f;
private static final float PAPI_SCALE_EPSILON = 0.01f;
private static final BlockState WHITE = Blocks.CONCRETE.white().defaultBlockState();
private static final BlockState RED = Blocks.CONCRETE.red().defaultBlockState();
```

`PAPI_CENTER_OFFSET = 1.5`、`THRESHOLDS`、`WHITE_STATE` / `RED_STATE` 两个静态 `BlockRenderState` **都不用动**。

### 3.2 识别条件

```java
// 旧
private static boolean isPapiHead(Display.BlockDisplay display, BlockState state) {
    boolean colourState = state.is(Blocks.CAVE_AIR)
            || (state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == 8);
    ...
    return Math.abs(scale.x() - PAPI_SCALE) <= PAPI_SCALE_EPSILON
            && Math.abs(scale.y() - 1.0f) <= PAPI_SCALE_EPSILON
            && Math.abs(scale.z() - PAPI_SCALE) <= PAPI_SCALE_EPSILON;
}

// 新
private static boolean isPapiHead(Display.BlockDisplay display, BlockState state) {
    boolean colourState = state.is(Blocks.CONCRETE.white()) || state.is(Blocks.CONCRETE.red());
    ...
    return Math.abs(scale.x() - PAPI_SCALE_X) <= PAPI_SCALE_EPSILON
            && Math.abs(scale.y() - PAPI_SCALE_Y) <= PAPI_SCALE_EPSILON
            && Math.abs(scale.z() - PAPI_SCALE_Z) <= PAPI_SCALE_EPSILON;
}
```

### 3.3 清理

- 删掉不再使用的 `import net.minecraft.world.level.block.LightBlock;`
- 注释里 `light[level=8] / cave_air` 的描述改成 `white_concrete / red_concrete`

## 4. 兼容性

- **不能同时兼容旧包**：识别条件换了之后，≤26.7.0 的旧灯头（`light[8]`/`cave_air`）不再被覆盖，会退回服务端"最近玩家"逻辑（能跑，但多人各自视角失效）。
- 建议：模组 `fabric.mod.json` 或 README 里注明「需要 Mcoo-Lights-Addition **26.8.0+**」；或按下面方式做双版本兼容（可选）：

  ```java
  // 可选：同时认新旧（渲染状态要跟识别结果对应，否则外观会错）
  boolean oldState = state.is(Blocks.CAVE_AIR)
          || (state.is(Blocks.LIGHT) && state.getValue(LightBlock.LEVEL) == 8);
  boolean newState = state.is(Blocks.CONCRETE.white()) || state.is(Blocks.CONCRETE.red());
  ```
  注意旧灯头的 scale 是 `[1.6667, 1, 1.6667]`、新灯头是 `[0.6, 0.6, 0.075]`，两条 scale 校验要分开写。

## 5. 数据包侧注意事项（给灯光项目自己）

`papi_head_update.mcfunction` **每 5 tick** 会用 `data merge` 重设灯头 `transformation`，那里也写死了 scale/rotation。
改灯头几何时**两处都要改**（召唤处 + 这个 tick merge），否则会出现"4 个大立方体拼成一整块板"的现象（26.7.0→26.8.0 已经踩过）。

## 6. 验证清单（模组侧）

1. `gradle build`（客户端）通过；
2. 启动客户端，确认无 Mixin 报错；
3. 进装有 Mcoo-Lights-Addition 26.8.0 的世界，面朝 PAPI 上下移动：
   - 每条跑道 4 个灯头颜色随视角变化；
   - 两个玩家同时看同一台 PAPI，颜色各自独立；
   - 服务端没装模组也照常（数据包兜底）。
4. 截图或日志存 `tests/`（按本项目铁律八）。

## 7. 参考

- 数据包侧契约：`E:\Harness\Mcoo-Lights-Addition\docs\PAPI-MOD-CONTRACT.md`
- 灯头/灯体件表：`E:\Harness\Mcoo-Lights-Addition\tools\gen_papi.py`
- 几何与渲染链：`E:\Harness\Mcoo-Lights-Addition\docs\DISPLAY-RENDERING.md` §4.3
