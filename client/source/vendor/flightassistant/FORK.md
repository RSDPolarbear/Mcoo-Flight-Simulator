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
