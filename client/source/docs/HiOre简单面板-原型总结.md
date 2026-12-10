# HiOre 简单面板原型 · 效果与问题总结

日期：2026-12-05  
范围：只评估/试验简单面板；**硬核面板、EFB、FA、桶滚逻辑均未改动**。  
状态：**本地原型，未接入正式发布入口**。

---

## 1. 这次做了什么

### 目标

把当前手写坐标的简单面板，替换为 HiOre（Bedrock OreUI 风格）界面：

- 保留 FA 总开关 / HUD / 安全功能
- 保留高度呼号与音量
- 保留桶滚开关、灵敏度、平滑、反转俯仰
- 保留按键绑定入口
- 硬核面板完全不动

### 技术接入

- HiOre 版本：`26.45.53+26.2`
- Minecraft 26.2 / Fabric Loader 0.19.3 / Java 25 / Loom 1.19.4 均匹配
- HiOre 作为**独立前置**，以 `compileOnly` 方式参与编译，不塞进正式模组 jar
- 新建 `HiOreSimpleScreen`，通过 `HiOreHost.mount()` 挂载 `SceneBuilder` 场景
- 新建 `HiOreSupport` 检测 HiOre；没有安装时回退旧简单面板
- 原型入口默认关闭，需要 JVM 参数才会启用

### 原型入口

```text
-Dbetterelytra.experimentalHiOre=true
```

或直接自动打开调试界面：

```text
-Dbetterelytra.debugOpen=hiore
```

测试文件：

```text
E:\Harness\Mcoo-Flight-Simulator\client\dist\HiOre测试版\
```

测试实例：

```text
E:\Harness\Mcoo-Flight-Simulator\tests\profiles\hiore\launch.bat
```

---

## 2. 目前实际效果

### 能正常工作的部分

- HiOre 前置能被 Fabric 正常加载
- 与当前 26.2 客户端、FA、桶滚、YACL 等能一起启动
- HiOre 面板能成功挂载并显示
- OreUI 风格的深色面板、开关、滑块能画出来
- 中文标签可以显示
- 没有崩溃或 Mixin 冲突
- 未安装 HiOre 时不会影响正式客户端；旧简单面板仍然可用

### 实际画面表现（滚动高度修复后）

当前原型已经能正常纵向滚动：

- 顶部标题、说明、分节标题能显示
- FA 三个开关、告警音量、高度呼号等能依次排列
- 滚动区域会撑满面板剩余高度
- 后续的滚筒、按键、面板按钮可以通过滚动看到
- 未安装 HiOre 时仍然回退旧简单面板

最新截图：

```text
E:\Harness\Mcoo-Flight-Simulator\tests\captures\hiore-simple.png
```

仍待完善：

- 滑块没有实时数值文本
- 按键捕获、冲突提示还没有经过完整点击测试
- 一页内容偏长，后续可以按“飞行辅助 / 高度呼号 / 滚筒 / 按键”分页或折叠

---

## 3. 主要问题

### 3.1 滚动高度问题（已定位并修复）

之前表现为：

- 只显示前几个开关
- 下方一大块空白
- 内容在很窄的滚动条区域里滚动

原因不是窗口太小，而是 `OreScrollPane` 默认高度被设为 `SCROLL_HEIGHT` 这个小尺寸，不会自动撑满父面板。

修复方式：

```java
scrollPane.style().height(0.0f).flexGrow(1.0f);
scrollPane.content().style().minHeight(2200.0f);
```

修复后页面可以正常滚动，控件不再被压成一条。

当前仍有布局优化空间：

- 每个开关上方单独放标签，纵向空间利用率一般
- 长页面需要分页或折叠
- 滑块数值反馈还不够直观

### 3.2 toggle / slider 没有直接回调

HiOre 的 `SceneBuilder` 中：

- `button()` 有 `Runnable` 回调
- `toggle()` 没有回调
- `slider()` 没有回调
- `keybind()` 有控件，但没有直接回调

原型只能通过遍历组件树、轮询控件状态来同步：

- 开关状态
- 滑块数值
- 按键码

这带来几个问题：

- 控件顺序必须和绑定顺序严格一致
- 滑块拖动时会频繁触发配置保存
- 无法方便地显示实时数值
- 控件树结构变化后容易错位

### 3.3 按键绑定只解决了“显示和捕获”

HiOre 确实提供了 `OreKeybind` / `.keybind(KeyConflictPolicy, int)`：

- 可以显示键名
- 点击后进入捕获状态
- 捕获后更新 `keyCode`
- `KeyConflictPolicy.WARN` / `ALLOW` 控制冲突提示
- `isCapturing()`、`keyCode()` 可以读取

但它**不负责真正绑定 Minecraft 的 `KeyMapping`**：

- 没有 `onChange` 回调
- 需要轮询 `keyCode()` 和 `isCapturing()`
- 捕获结束后要自己写回 `KeyMapping`
- 需要自己调用 `KeyMapping.resetMapping()` 和保存 `options`

另外，adapter 的冲突检测只比较两个键码是否相同，并不会扫描原版完整按键表。  
所以“和别的模组冲突”的完整检测仍然要我们自己做。

当前原型代码里已经写了轮询和写回 `KeyMapping` 的逻辑，但因为滚动区域的点击命中问题，下面的按键控件还没有经过完整点击测试。

### 3.4 字体/字号有坑

最初用 `TypeRole.TITLE` 显示中文标题时出现方框（字体缺字），改用 `TypeRole.HEADING` 后中文正常。

说明：

- HiOre 不同 TypeRole 的字体覆盖范围不同
- 中文标题不能直接套默认 TITLE 样式
- 后续所有中文标签都需要逐项确认字体

### 3.5 LGPL-3.0 许可证

HiOre 是 **LGPL-3.0-only**，本项目整体为 **GPL-3.0-only**。

因此：

- 不建议把 HiOre 的 6MB jar 直接塞进当前单 jar
- 作为独立前置最稳妥
- 如果将来要内置，需要满足 LGPL 的源码、声明、替换等义务

### 3.6 版本较新，API 可能变化

HiOre 当前版本还比较新，`SceneBuilder` 的布局/回调能力可能继续变化。

如果现在深度绑定，后续升级需要跟着改。

---

## 4. 当前结论

```text
HiOre 本身可用
简单面板能挂载
OreUI 风格能显示
滚动高度问题已修复
控件状态同步仍需要自己维护
```

所以：

- **没有替换正式简单面板**
- **没有影响硬核面板**
- **没有把 HiOre 打进正式 jar**
- 正式客户端仍然使用原来的简单面板
- 测试版只通过 JVM 参数或测试实例打开

---

## 5. 后续可选方案

### 方案 A：继续做，但改用自定义 OreWidget 层

不再依赖 `SceneBuilder` 的长表单/滚动布局，直接搭控件树：

- 自己控制每个控件的位置和高度
- 自己接开关/滑块/按键回调
- 只使用 HiOre 的绘制、主题、输入和字体

工作量更大，但最有机会做出真正可用的标准简单面板。

### 方案 B：只用 HiOre 做视觉外壳

- 背景、标题、分组、按钮壳用 HiOre
- 开关/滑块/按键继续用现有控件

视觉上更统一，但不是真正的 OreUI 控件体系。

### 方案 C：等 HiOre 更新

等 `SceneBuilder` 的滚动表单和回调能力完善后再接。

### 方案 D：保留现有简单面板

最稳，不改动现有可用界面。

---

## 6. 作者文档里的相关说明

HiOre 的 README 只是入口，完整文档在 GitHub Wiki。

### 有使用手册

Wiki 包含：

- 安装 / 快速开始
- 架构与模块
- 主题与字体
- 组件总览 / 基础控件 / 导航 / 滚动布局 / 浮层
- 自定义绘制
- 官方演示 mod
- 常见问题

其中和当前问题最相关的是：

- **滚动与页面布局**  
  https://github.com/GeminiAlpha-1/HiOre/wiki/Components-Scrolling-Layout

  作者明确提到：

  - `scrollPane` 内容要用 `minHeight` 锁定高度，避免被父 flex 压扁
  - 长表单建议用 `PageLayout.singlePage`
  - `row` / `column` 是普通 `OreSurface(CARD)`，不是透明分组层

- **基础控件**  
  https://github.com/GeminiAlpha-1/HiOre/wiki/Components-Basic

  文档确认：

  - Button 有回调
  - Toggle / Slider 主要靠直接构造后的 `setOn` / `setValue`
  - Keybind 只说明控件行为，没有直接回调

- **常见问题**  
  https://github.com/GeminiAlpha-1/HiOre/wiki/FAQ

  作者建议遇到问题去 GitHub Issues 提供：Minecraft/Fabric 版本、HiOre 版本、复现步骤、`latest.log` 和截图。

### 作者给的解决方向

对滚动/长表单问题，作者给的官方方向是：

```text
scrollPane 内容设置 minHeight
或使用 PageLayout.singlePage
```

但当前 `SceneBuilder` 没有直接暴露 `minHeight` 方法，`PageLayout.singlePage` 又需要 `ComponentContext`，属于 adapter 级高级用法。  
我在原型里尝试对 `OreScrollPane.content()` 设置 `minHeight`，仍没有完全恢复布局，说明还需要按 PageLayout 或自定义控件层重做，不能只补一个高度值。

### 作者没有提供的

- 没有 Toggle / Slider 的 `onChange` 回调 API
- 没有现成的“设置表单”完整示例，只有 `HiOreSceneDemoScreen` 的简单控件链
- 没有针对本项目的布局案例
- 仓库目前没有公开 Issue 记录，无法确认作者是否处理过同类问题

### 可以直接参考的官方示例

- Showcase（14 页，包含滚动、页面布局模板、表单控件）  
  https://github.com/GeminiAlpha-1/HiOre/wiki/Showcase

- 极简 SceneBuilder 示例  
  `HiOreSceneDemoScreen`

---

## 7. 相关文件

```text
E:\Harness\Mcoo-Flight-Simulator\client\src\main\java\dev\betterelytra\gui\HiOreSimpleScreen.java
E:\Harness\Mcoo-Flight-Simulator\client\src\main\java\dev\betterelytra\gui\HiOreSupport.java
E:\Harness\Mcoo-Flight-Simulator\client\dist\HiOre测试版\
E:\Harness\Mcoo-Flight-Simulator\tests\captures\hiore-simple.png
```

HiOre 仓库：

- https://github.com/GeminiAlpha-1/HiOre
- https://github.com/GeminiAlpha-1/HiOre/blob/main/README.md

---

## 8. 最新进展：分页版

已把滚动表单改成 **10 页 Tab**，不再依赖 OreScrollPane，从而绕开滚动命中 bug。

页面：

1. 飞行
2. 呼1
3. 呼2
4. 呼3
5. 滚1
6. 滚2
7. 滚3
8. 键1
9. 键2
10. 面板

已验证：

- Tab 可以点击切换
- 第二页控件可以点击
- 100 格开关点击后状态从 ON 变为 OFF
- 按键页可以显示键位控件

按键页自动化测试中，发送 K 后控件显示为 Pause，暂不确定是 SendKeys 注入问题还是 HiOre 捕获问题；需要手动点击后按 K 再确认。

当前仍待完善：

- 滑块没有实时数值文本
- 按键捕获和冲突提示需要手动验证
- Tab 名称为了宽度做了缩写
- 分页按钮和整体排版还可以继续收紧
