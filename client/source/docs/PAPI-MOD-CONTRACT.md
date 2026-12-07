# 灯光项目 → 飞行模拟模组：PAPI 对接约定

> **26.8.0 契约变更**：识别用的 `block_state` 与 `scale` 都换了（灯头改成原版混凝土方块）。
> 完整交接文档（含逐段代码）：`docs/PAPI-HANDOFF-26.8.0.md`。
> 模组侧实现见 `docs/PAPI-RENDER-HANDOFF.md`（同名文件已放到飞行模拟项目 `docs/` 下）。

## 数据包保证的信号（模组可依赖）

- 一盏 `PAPI灯` = 1 个灯体 + 4 个灯头，全部是 `minecraft:block_display`
- **灯头（4 个）**：`minecraft:white_concrete`（当前白）或 `minecraft:red_concrete`（当前红）
- **灯头 `transformation`**：`scale = [0.6, 0.6, 0.075]`（世界尺寸 0.6 × 0.6 × 0.075 格），`left_rotation` 为朝向
- **灯体（不参与识别）**：7 个 `minecraft:gray_concrete` 块（底座 / 立柱 / 5 格横梁 / 4 块灯箱面板）
- 灯罩中心 = 实体 y + **1.5**；灯头朝局部 −Z 前移 **0.06**（从面板凸出，不影响角度计算）
- 灯头朝向：模型局部 **-Z** 为灯面法线
- 4 个灯头沿灯面方向间距 **1.1667 格**；i0（local X 最小）→ i3

> 实体 Tags 不同步到客户端，不能用 tag 识别；用 `block_state` + `scale` 判别。

## 颜色判定（数据包与模组必须一致）

- 阈值：3° ± 1.6° / ± 3.2°（灯头 i0..i3 = **6.2° / 4.6° / 1.4° / -0.2°**）
- 判定：视线角 > 阈值 → 白，否则红
- 只对灯面正面（前向距离 > 0）生效；背面保持上一次颜色

## 服务端行为（未装模组时的兜底）

- 每 5 tick 取最近玩家（正面 10 格内不更新，带 ±10% 迟滞）
- 160 格内无玩家 → 全白
- 靠切换灯头 `block_state` 实现颜色

## 修改时的注意

- 改变灯头几何/位置/缩放 → **两处**都要改：`convert_now.mcfunction` 的召唤、`papi_head_update.mcfunction` 里每 5 tick 的 `data merge`
- 改变阈值 → 数据包与模组两边同时改
- 改变识别用的 `block_state` / `scale` → 必须同步 `tools/gen_papi.py`、本文件与模组侧常量，并让对方项目升级版本
