# [Bug] OreScrollPane 滚动后，内容控件无法点击（hit-test 未计入 scrollY）

## 摘要

`OreScrollPane` 渲染内容时会按照滚动偏移移动，但鼠标命中和指针事件仍使用**未滚动前的坐标**。  
结果是：滚动后新显示出来的 Toggle / Slider / Button / Keybind 等控件可以被看到，却无法点击。

这个问题会让任何内容高度超过滚动视口的设置页在滚动后变得不可交互。

## 环境

| 项目 | 值 |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | 0.19.3 |
| Fabric API | 0.160.0+26.2（HiOre 实际可加载） |
| HiOre | 26.45.53+26.2 |
| Java | 25 |
| 环境 | 客户端，Fabric |
| GUI scale | 2 / 3 都能复现 |
| 接入方式 | 独立前置 mod |

## 复现步骤

1. 新建一个 Screen，使用 `HiOreHost.mount` 挂载 `SceneBuilder`。
2. 放一个 `scrollPane`，内容高度明显超过视口：
   ```java
   SceneBuilder.create(SceneSize.LARGE)
           .scrollPane(ScrollBarPolicy.AUTO,
                   SceneBuilder.column()
                           .toggle(true)
                           .toggle(true)
                           // 再放 8–10 个 toggle / button
                           .toggle(true))
           .build();
   ```
3. 打开界面，用滚轮向下滚动。
4. 点击滚动后新出现的控件。

也可以在我们的测试页面复现：

```text
E:\Harness\Mcoo-Flight-Simulator\tests\captures\hiore-simple.png
```

页面行为：

- 初始可见的「FA 总开关」「HUD」「安全功能」能点击
- 向下滚动后出现的「高度呼号」及以下控件，点击没有反应
- 滚轮滚动本身正常
- 滚动条拖动也正常
- 控件渲染位置正确，只是点击不到

## 预期行为

滚动后，鼠标命中测试应该使用**滚动后的内容坐标**。  
点击画面上看到的 Toggle 就应该切换它；点击画面上的 Button 就应该触发回调。

## 实际行为

- 只有初始未滚动时位于视口内的控件能响应
- 滚动后进入视口的控件无法点击
- 控件不是被禁用，回调也没有触发
- 看起来是 hit-test 仍然按未偏移的 bounds 计算

## 代码分析

在 `OreScrollPane` 中：

- `renderBackground` / `renderForeground` 对 content 使用了 `pushTransform(0, -scrollY)`，所以绘制位置正确
- `hitTest(float x, float y)` 只处理了滚动条区域，然后调用 `super.hitTest(x, y)`
- 没有对内容区域执行 `y + scrollY` 的坐标转换

同时 `ComponentTree.dispatch` 会把原始 `IInputEvent.x()/y()` 直接传给命中的子控件：

- `pointerDown(x, y)`
- `pointerMove(x, y)`
- `pointerUp(x, y)`

因此子控件的 layout bounds 仍是未滚动坐标，渲染位置和点击位置不一致。

简化示意：

```text
渲染：
content 在 y = originalY - scrollY

点击：
mouse y 仍按 originalY 去找 content
→ 找不到滚动后显示的子控件
```

## 影响范围

这不是单个 Toggle 的问题，而是 `OreScrollPane` 的输入坐标处理问题：

- 长设置表单
- 列表
- 可滚动页面模板
- 任何需要滚动后继续交互的内容

对于设置界面属于高严重度/阻塞级问题。

## 建议修复

在 `OreScrollPane` 内处理内容坐标转换，例如：

```java
public OreWidget hitTest(float x, float y) {
    if (scrollbar area) {
        return this;
    }
    // content 的 hit test 坐标需要加回 scrollY
    return content.hitTest(x, y + scrollY);
}
```

但仅仅修 `hitTest` 还不够，因为 `ComponentTree` 随后会把**原始坐标**传给控件。更完整的方案是：

1. `OreScrollPane` 捕获内容区域的指针事件；
2. 在 `pointerDown/Move/Up` 中把 `y` 加上 `scrollY` 后转发给内容；
3. 或者让输入管线支持 `pushTransform`，让事件坐标和渲染使用同一套变换。

滚动条命中仍应使用未偏移坐标。

## 回归测试建议

增加一个测试：

```text
创建 10 个 Toggle -> 滚动到底部 -> 点击最后一个 Toggle -> 断言状态变化
```

也建议覆盖：

- Slider 拖动
- Button 点击
- Keybind 捕获
- 滚动条拖动和内容点击不冲突

## 备注

这是使用官方 `SceneBuilder.scrollPane` 就能复现的问题，不需要自定义控件或额外绘制。  
当前项目只能临时改用分页/Tab 来绕开，不能作为长表单的正式解决方案。

---

## 26.45.55+26.2 复测记录

作者已发布 **26.45.55+26.2**，commit 说明包含：

- scroll-pane input offset
- control change callbacks
- CJK title font fallback

复测结果：

- HiOre 26.45.55 正常加载
- 滚动区域可以正常滚动
- 新版 Toggle / Slider / Keybind 回调 API 可以使用
- 但滚动后点击“5 格”开关，状态仍然没有变化
- 点击前后截图：

  - E:\Harness\Mcoo-Flight-Simulator\tests\captures\hiore-new-scrolled.png
  - E:\Harness\Mcoo-Flight-Simulator\tests\captures\hiore-new-click.png

也就是说：

- 滚动绘制已正常
- 滚动后点击在自动化测试里仍然失败
- 需要手动点击确认；如果手动也失败，说明 input offset 只修了 hitTest，事件坐标仍未同步

从新代码行为看：

- OreWidget.hitTest 已经使用 inputOffsetY 做子控件命中
- 但指针事件 pointerDown/Move/Up 的坐标是否能拿到同一偏移，仍需确认
