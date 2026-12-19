# libs/ —— 第三方编译前置（不随仓库分发）

本目录**不包含**任何第三方模组或库的 jar；`.gitignore` 已忽略 `libs/*.jar`。
从源码构建 `me_parallel_compat` 前，请自备下列文件并按文件名放入本目录（版本为编写时
`build.gradle` 的 `compileOnly` 所针对的版本；均为上游模组/库，不是本项目的产物）：

| 放入的文件 | 对应模组 / 库（modId） | 版本（来自 jar 元数据） | 构建期用途 | 运行期（TOML） |
|---|---|---|---|---|
| `libs/mi.jar` | Modern Industrialization（`modern_industrialization`） | 2.5.12 | MI 机器、配方、仓、能量 API | **required** |
| `libs/me.jar` | Modern Energistics（`modernenergistics`） | 1.0.0 | MI 样板供应器、桥接仓、`BatchDispatch` / `MachineBridge` | **required** |
| `libs/parallel.jar` | miparallelhatch（`miparallelhatch`） | 1.1.12 | `IParallelCrafterComponent` | **required** |
| `libs/ae2.jar` | Applied Energistics 2（`ae2`） | 19.2.19（运行时要求 `[19.2.17,20)`） | `PatternProviderLogic`、`PatternProviderMenu`、`Upgrades` 等 | **required** |
| `libs/GrandPower.jar` | Grand Power（`grandpower`） | 3.0.0 | MI 的必需传递前置；`MIEnergyStorage` 继承其 `ILongEnergyStorage`，编译 `HatchVariants` 的匿名实现时 javac 需要该类型 | 由 MI 的必需依赖保证在场（本模组不重复声明） |
| `libs/advancedae.jar` | AdvancedAE（`advanced_ae`） | 1.6.12 | 仅编译**可选**的 AdvancedAE 镜像上游适配 `mirror/AdvancedAeCompat`、`mirror/AdvancedAeMirrorTarget`；核心类不引用其类型 | **optional**；缺席时 AE2 原生上游照常，可选适配类不加载 |
| `libs/mi_oversize_hatch.jar` | mi_oversize_hatch（`mi_oversize_hatch`） | 1.0.4 | 仅编译**可选**混入 `mixin/BridgeHatchStackUpgradeMixin`（`StackUpgradeComponent`、`StackUpgradeSlotPanel`、`IStackSizeMultiplierUpgradable` 等） | **optional**；缺席时该混入由 `OptionalMixinPlugin` 跳过，核心仓档位混入仍生效 |
| `libs/tesseract_api.jar` | Tesseract API（`tesseract_api`） | 1.12.23 | 仅编译**可选**混入 `mixin/ModularCrafterTickRecipeMixin`（目标 `AbstractModularCrafterComponent`） | **optional**；缺席时该混入由插件跳过，核心并行修补不变 |
| `libs/thunderbolt.jar` | Thunderbolt Core（`thunderbolt`） | 2.0.3 | 仅编译**可选**混入 `mixin/PatternProviderLogicBatchMixin`（`IBatchCraftingProvider`）；算法本体 `batch/BatchPushCore` 不引用它 | **optional**；缺席时该混入由插件跳过，AE2 类不实现可选接口 |

说明：

- 这 9 个 jar 只参与编译（`compileOnly`），不会被打进本模组的 jar；运行期由游戏 `mods/` 中安装的对应模组提供。
- **运行时只有前 5 行中的 4 个模组（MI、ME、miparallelhatch、AE2）是本模组直接必需的**（外加 NeoForge 与 Minecraft）；`advancedae`、`mi_oversize_hatch`、`tesseract_api`、`thunderbolt` 在 `neoforge.mods.toml` 中为 `optional`，但因源码仍包含对应可选增强实现，**完整构建整个工程仍需这 4 个 jar 参与编译**。
- 仓库旧清单里出现过的 `libs/miparallelhatch.jar` 与 `libs/parallel.jar` 曾是完全相同的副本，现只保留 `parallel.jar` 一个条目。
- `appflux`（AppliedFlux）、`extendedae`、`ae2lt`、`ae2cs`、`pigmeecraft`、`mimsf`、`miviewer`、`ldlib2` 等 jar 不是编译输入，**不需要**放进这里才能 `gradlew build`。其中 `appflux`、`extendedae`、`ae2lt`、`ae2cs`、`pigmeecraft` 是可选的运行时联动/资源软引用，见根目录 README 与 `src/main/resources/META-INF/neoforge.mods.toml`。
- 第三方 jar 的版权归各自作者，请从各自官方发布渠道获取；不要把它们提交到本仓库。
- 如换用更新版本的上游 jar 导致编译失败，请对齐 `gradle.properties` 的 `neo_version` 并先核对源码里混入目标（尤其是 Tesseract API 与 Modern Energistics 的版本配对、AE2 范围）。可选模组缺席的运行行为未做本次实机验证。
