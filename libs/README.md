# libs/ —— 第三方编译前置（不随仓库分发）

本目录**不包含**任何第三方模组或库的 jar；`.gitignore` 已忽略 `libs/*.jar`。
从源码构建 `me_parallel_compat` 前，请自备下列文件并按文件名放入本目录（版本为编写时
`build.gradle` 的 `compileOnly` 所针对的版本；均为上游模组/库，不是本项目的产物）：

| 放入的文件 | 对应模组 / 库 | 版本（来自 jar 元数据） | 源码中用途 |
|---|---|---|---|
| `libs/mi.jar` | Modern Industrialization（modId `modern_industrialization`） | 2.5.12 | MI 机器、配方、仓、能量 API |
| `libs/me.jar` | Modern Energistics（modId `modernenergistics`） | 1.0.0 | MI 样板供应器、桥接仓、`BatchDispatch` / `MachineBridge` |
| `libs/parallel.jar` | miparallelhatch（modId `miparallelhatch`） | 1.1.12 | `IParallelCrafterComponent` |
| `libs/ae2.jar` | Applied Energistics 2（modId `ae2`） | 19.2.19（运行时要求 `[19.2.17,20)`） | `PatternProviderLogic`、`PatternProviderMenu`、`Upgrades` 等 |
| `libs/advancedae.jar` | AdvancedAE（modId `advanced_ae`） | 1.6.12 | `AdvPatternProviderLogicHost`（镜像上游适配直接链接） |
| `libs/mi_oversize_hatch.jar` | mi_oversize_hatch（modId `mi_oversize_hatch`） | 1.0.4 | `StackUpgradeComponent`、`StackUpgradeSlotPanel`、`IStackSizeMultiplierUpgradable` |
| `libs/tesseract_api.jar` | Tesseract API（modId `tesseract_api`） | 1.12.23 | 混入目标 `AbstractModularCrafterComponent` |
| `libs/thunderbolt.jar` | Thunderbolt Core（modId `thunderbolt`） | 2.0.3 | `IBatchCraftingProvider` |
| `libs/GrandPower.jar` | Grand Power（modId `grandpower`） | 3.0.0 | MI 的必需传递前置；`MIEnergyStorage` 继承其 `ILongEnergyStorage`，编译 `HatchVariants` 的匿名实现时 javac 需要该类型 |

说明：

- 这 9 个 jar 只参与编译（`compileOnly`），不会被打进本模组的 jar；运行期由游戏 `mods/` 中安装的对应模组提供（其中 Grand Power 由 MI 自己的必需依赖保证在场）。
- 仓库旧清单里出现过的 `libs/miparallelhatch.jar` 与 `libs/parallel.jar` 曾是完全相同的副本，现只保留 `parallel.jar` 一个条目。
- `appflux`（AppliedFlux）、`extendedae`、`ae2lt`、`ae2cs`、`pigmeecraft`、`mimsf`、`miviewer`、`ldlib2` 等 jar 不是编译输入，**不需要**放进这里才能 `gradlew build`。其中可作为运行时前置/可选软引用的模组见根目录 README 与 `src/main/resources/META-INF/neoforge.mods.toml`。
- 第三方 jar 的版权归各自作者，请从各自官方发布渠道获取；不要把它们提交到本仓库。
- 如换用更新版本的上游 jar 导致编译失败，请对齐 `gradle.properties` 的 `neo_version` 并先核对源码里 mixin 目标（尤其是 Tesseract API 与 modern-energistics 的版本配对）。
