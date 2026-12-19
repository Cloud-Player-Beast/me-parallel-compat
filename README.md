# ME Parallel Compat

面向 **Minecraft 1.21.1 / NeoForge 21.1.x（Java 21）** 的兼容模组，modId **`me_parallel_compat`**。
**首要目的**是让 **miparallelhatch（MI 并行控制仓）** 与 **Modern Energistics（ME）** 协同工作；
在此核心之上，再为 MI / ME / AE2 生态提供可选的镜像供应器增强、供应器变体与仓变体能力。

当前版本：**0.21.1**（作者：Cloud-Player-Beast；许可证：All Rights Reserved）。

> **0.21.1 的重要变更（兼容口径）**：运行时硬前置收敛为 **6 个 required** —— NeoForge、Minecraft、Modern Industrialization、Modern Energistics、miparallelhatch、AE2。
> `advanced_ae`、`mi_oversize_hatch`、`tesseract_api`、`thunderbolt`、`appflux`、`extendedae`、`ae2lt`、`ae2cs`、`pigmeecraft` **全部改为 optional**。
> 这不是只改 TOML 标签：直接链接可选类型的代码已从恒载路径迁到隔离适配类或由 `OptionalMixinPlugin` 按在场与否应用的混入；缺席时核心加载/织入路径不再解析这些类型。详见 §1 与 §3。
> **0.21.1 修正**：0.21.0 的 Mixin 插件探针曾用 `Class.forName(..., false, ...)`，会在准备阶段提前加载 Tesseract 目标类，触发其他模组的 `MixinTargetAlreadyLoadedException`；该构建已判定失败、未发布。0.21.1 改为仅查询 `.class` 资源是否存在，不定义、不加载目标类。

> **0.20.0 以来的变动**：原先内置的 **NeoForge Hammer 已于 0.20.0 整体迁出**为独立模组 `neoforge_hammer`，本工程与 0.21.1 jar 仍不含它的类/注册/资源/配方/语言键/标签项。

---

## 1. 功能

### 1.1 主兼容：并行控制仓 × Modern Energistics 批量完成通知修补（恒载核心）

- **`CrafterComponentMixin`**（恒载混入，注入 MI 的 `CrafterComponent.tickRecipe`）：
  - MI 机器装了 `miparallelhatch` 并行仓时，一批并行 `N` 份只触发一次配方完成回调，而 ME 的批量锁账本期望收到 `N` 次 `completed()`，导致欠账后锁不解、供应器停止投料。
  - 补丁记录运行期间见过的最大并行数，批次完成时补发 `N−1` 次完成通知；并带「连续 40 tick 无活跃配方而锁仍忙」的断料兜底，把锁结账到 0 让 ME 重新推料。
  - 只在检测到并行数大于 1 的并行机器上生效；普通机器不介入。
  - 依赖仅为 MI（混入目标 `CrafterComponent` / `MachineBlockEntity`）、miparallelhatch（`IParallelCrafterComponent`）、ME（`MachineBridge` 等）与 NeoForge/MC；**与 Tesseract、AdvancedAE、Thunderbolt、mi_oversize_hatch、AppliedFlux 等可选模组没有直接引用**。0.21.1 未改本类逻辑（与 0.20.0 源码/字节码一致）。
- **`PatternProviderLogicAccessor`**（恒载混入，AE2 `PatternProviderLogic` 的字段访问器）：为镜像/供应器提供 `patterns` / `patternInputs` 访问；只依赖必需前置 AE2。

### 1.2 可选增强：Tesseract API tickRecipe 兼容

- **`ModularCrafterTickRecipeMixin`**（混入 `AbstractModularCrafterComponent`，priority 100，`@Overwrite tickRecipe`）：
  - 仅在 **`tesseract_api` 在场**时由 `OptionalMixinPlugin.shouldApplyMixin` 允许应用；缺席时 Mixin 框架跳过且不加载该混入类。
  - 在场时：Tesseract API 1.12.23 把 `clearLocks()` 移进了 `resetFinishedState()`，使 ME 1.0.0 的 `ModularCrafterMixin` 注入点消失（0/1 注入失败）。本混入提供与 1.12.23 反编译逻辑等价的 `tickRecipe()`，仅将 `resetFinishedState()` 原地展开，让 `clearLocks()` 调用点回到 `tickRecipe()` 中，供 ME 的混入重新注入。批处理账本在「做完的下一个 tick 开头」结账，比原来晚 1 tick。
  - **升级 Tesseract API 后必须重新对比此文件**；若上游自行把 `clearLocks()` 移回 `tickRecipe()`，应移除本混入。它是可选的 Tesseract 版本桥接，不属于 ME×miparallelhatch 主补丁（主补丁见 1.1）。

### 1.3 可选增强：Thunderbolt / AE2LT 批量投料

- 算法本体恒载于普通类 **`batch/BatchPushCore`**（不引用 Thunderbolt 或任何可选类型，只依赖 ME/AE2/MI/Minecraft）；它在没有 Thunderbolt 时不会被任何核心路径调用。
- **`PatternProviderLogicBatchMixin`** 现在只做接口适配：**仅当 `thunderbolt` 在场**时由 `OptionalMixinPlugin` 应用，把 Thunderbolt 的 `IBatchCraftingProvider` 织入 AE2 `PatternProviderLogic`，并把 `getBatchCapacity` / `pushBatch` 原样委托给 `BatchPushCore`。只对 `modernenergistics:` 命名空间下的 MI 样板供应器报告容量与推送。
- `getBatchCapacity`：目标机器空闲且输出已清空时报告 `Long.MAX_VALUE`，否则报告 0，避免 AE2LT 白抽一大批材料。
- `pushBatch`：借助 ME 的 `BatchDispatch` 线程上下文与 `SingleMachineProvider.fits` 纯模拟探测，用指数探测 + 二分求当前最多能塞入的份数，再执行一次真实推送；按 Thunderbolt 约定返回「没塞进去的份数」= `copies − accepted`（0.20.0 算法原样迁入 `BatchPushCore`）。
- **缺席时**：该混入不应用、不加载，`PatternProviderLogic` 不会实现 `IBatchCraftingProvider`，也不会缺类；没有 Thunderbolt/AE2LT 批量调度，但 §1.1 的 ME×并行仓完成通知修补完全不受影响。**AE2LT** 是这套批量接口的消费方且只被可选声明：只有 `thunderbolt` 与 `ae2lt` 同时在场时才有 AE2LT 批量调度实际消费本接口（静态分析，未实机）。

### 1.4 镜像 MI 样板供应器（单档）与绑定工具

注册 id（沿用 ME 注册入口，位于 `modernenergistics:` 命名空间并进入 ME 的创造模式标签页；核心只要求必需前置 ME+AE2，故始终注册）：

- `modernenergistics:mirror_mi_pattern_provider` —— 镜像 MI 样板供应器，**只有一档**；
- `modernenergistics:mirror_mi_binding_tool` —— 镜像样板绑定工具（铁锭 ×4 + 比较器合成）。

行为（以源码为准）：

| 方面 | 行为 |
|---|---|
| 样板来源 | 每次查询时从已绑定的上游 **现取**，镜像件自身逻辑仓固定 **0 个样板槽**，只把上游 `IPatternDetails` 实例缓存在内存表里，不复制、不落地样板物品 |
| 推料能力 | 继承 ME 的 `MIProviderEntity`：批量下单、只推相邻 MI 机器/桥接仓、产物回流等沿用 ME 逻辑 |
| 右键镜像件 | 打开**上游自己的界面**；未绑定或上游不可用时只给提示 |
| 上游类型（始终可用） | **AE2 系**样板供应器：AE2 / ExtendedAE / ME 的方块或线缆部件，走 `PatternProviderLogicHost` |
| 上游类型（可选增强） | **AdvancedAE** 样板供应器（`AdvPatternProviderLogicHost`）：**仅当 `advanced_ae` 在场时启用**；缺席时 AE2 系上游与镜像主体完全保留，只是不能选 AdvancedAE 供应器作上游 |
| 优先级 | `getPriority()` 读取时直接委托给上游，上游修改立即生效 |
| 配置同步 | 每 10 tick 把上游 `IConfigManager` 中镜像件也支持的设置（如阻断模式、终端可见性、配方锁等）同步过来 |
| 样板跟随 | 每 10 tick 重算；只有样板集合真的变化时才 `requestUpdate` 通知网络（避免查询路径递归导致 `StackOverflowError`） |
| 解除绑定 | 潜行 + 右键镜像件：解绑并清空本地样板表；上游被拆或区块卸载时也会清空样板快照，待上游恢复后自动重新同步 |
| 终端 | `isVisibleInTerminal() = false`（它没有自己的样板，不参与样板访问终端列表） |
| 链式镜像 | 拒绝把另一个镜像件当作上游 |

**AdvancedAE 可选隔离（0.21.1）**：`MirrorTarget`、`MirrorSync`、`MirrorBindingToolItem`、`MirrorLogic` 等恒载类不再出现 `AdvPatternProviderLogicHost` 的 import/签名/`instanceof`/重载。高级上游能力只在两个独立类中：`mirror/AdvancedAeMirrorTarget`（实现 `MirrorTarget` 的原 `AdvHost` 等价逻辑）与 `mirror/AdvancedAeCompat`（薄入口）。核心只有在 `OptionalMods.isLoaded("advanced_ae")` 为真时才调用 `AdvancedAeCompat`；缺席时该分支短路，辅助类不被加载，也就不解析 AdvancedAE 类型。AE2 原生上游检查始终先执行且不依赖 AdvancedAE。

绑定工具用法：

1. **右键**任意可作上游的样板供应器 → 记为上游（消息提示坐标）。AE2 系始终可识别；AdvancedAE 供应器仅在 `advanced_ae` 在场时可识别。
2. **右键**镜像件 → 绑定；上游区块未加载时提示稍后自动同步。
3. 之后**右键镜像件**即打开上游界面；**潜行 + 右键镜像件**解绑；**潜行 + 右键空气**清除工具里记的上游。
4. 对非镜像件潜行右键一律交还给方块（让 ME 的 MI 样板供应器仍可用潜行右键切换「锁住配方 / 保超频进度」）。

升级卡：在 common setup 之后遍历所有物品，查询 AE2 `Upgrades` 表里这些上游可安装的卡数（`ae2:pattern_provider`、`extendedae:ex_pattern_provider`、`advanced_ae:small_adv_pattern_provider`、`advanced_ae:adv_pattern_provider`，不存在的 id 自动跳过），照抄到镜像件上。`appflux` 的电网感应卡、`extendedae` 的卡等都通过 AE2 注册表动态带入；代码不引用 AppliedFlux/ExtendedAE 的类，后两者是可选前置；AdvancedAE 的升级卡来源也随 `advanced_ae` 可选。

### 1.5 Simple 与 Pigmee MI 样板供应器

借 ME 注册入口注册在 `modernenergistics:` 命名空间的独立方块，均继承 ME 的 `MIProviderEntity`（保留桥接/回流逻辑），只依赖必需前置注册；样板槽数与面板不同：

| id | 槽数 | 面板/样式 | 合成（无序） |
|---|---|---|---|
| `modernenergistics:simple_mi_pattern_provider`（初级 MI 样板供应器） | 5 | 复用 AE2 `PatternProviderMenu`；样式 `assets/ae2/screens/simple_mi_provider_menu.json`，背景贴图与两个标签键取自 **ae2cs** | `modernenergistics:mi_pattern_provider` + `ae2cs:simple_pattern_provider` + `modern_industrialization:analog_circuit` |
| `modernenergistics:pigmee_mi_pattern_provider`（猪咪 MI 样板供应器） | 3 | 自建 `PigmeeMIProviderMenu` / `PigmeeMIProviderScreen`；样式 `assets/ae2/screens/pigmee_mi_provider_menu.json`，背景贴图取自 **pigmeecraft** | `modernenergistics:mi_pattern_provider` + `pigmeecraft:pigmee_pattern_provider` + `modern_industrialization:digital_circuit` |

两者的菜单类型注册在本模组命名空间（`me_parallel_compat:simple_mi_provider_menu`、`me_parallel_compat:pigmee_mi_provider_menu`）。
`ae2cs` 与 `pigmeecraft` 只被资源文件（面板样式贴图/翻译键、配方原料）引用，代码不引用其类，是 optional：缺席时方块本身仍会注册，但对应面板缺背景贴图、对应配方因原料不存在而无法匹配/加载（静态推断，未做缺席实机测试）。

### 1.6 EV / 超导压 ME 输入输出桥接仓（ME I/O Hatch 变体）

在 `modernenergistics:` 命名空间下新增两种大型桥接仓，复用 ME 的 `BridgeHatchEntity` 全套桥接逻辑（物品/流体/能量、配方锁、产物回流等）：

| id | 档位 | 能量缓存（600 × 档位 EU） | 每个流体槽容量 | 合成（有序） |
|---|---|---|---|---|
| `modernenergistics:ev_me_io_hatch`（超高压 ME 输入/输出仓） | EV（8192 EU） | 4,915,200 EU | 4,096,000 mB | `CHC / HIH / CHC`：`modern_industrialization:annealed_copper_cable` ×4 + `highly_advanced_machine_hull` ×4 + `modernenergistics:me_io_hatch` ×1 |
| `modernenergistics:superconductor_me_io_hatch`（超导压 ME 输入/输出仓） | SUPERCONDUCTOR（128,000,000 EU） | 76,800,000,000 EU | 16,384,000 mB | `CHC / HIH / CHC`：`modern_industrialization:superconductor_cable` ×4 + `quantum_machine_hull` ×4 + `modernenergistics:me_io_hatch` ×1 |

- **`BridgeHatchEntityMixin`（恒载核心）**：只依赖必需前置 MI/ME，在 ME 桥接仓构造时按实际子类改写能量缓存、流体槽容量与方块实体类型；ME 原生基础仓 `modernenergistics:me_io_hatch` 保持原值（600 × HV 1024 = 614,400 EU，流体槽 1,024,000 mB）。**该核心混入不引用任何 `mi_oversize_hatch` 类型**，0.21.1 恒载，缺席堆叠升级时 EV/超导压仓的档位容量与类型仍生效。
- 为变体注册了独立的 `EnergyApi.SIDED`（可接收，连接档位按变体档位判断）、`AECapabilities.CRAFTING_MACHINE`、物品与流体能力。
- **可选增强：物品堆叠升级（`mi_oversize_hatch`）** —— 0.21.1 从核心混入拆出为独立 **`BridgeHatchStackUpgradeMixin`**：仅当 `mi_oversize_hatch` 在场时由 `OptionalMixinPlugin` 应用。应用时行为与原 0.20.0 的堆叠升级部分一致：给桥接仓（含变体）注册 `StackUpgradeComponent` 与 GUI 面板 `StackUpgradeSlotPanel`，并实现 `IStackSizeMultiplierUpgradable`，升级件变化时把 MI 物品槽单格上限从 64 提到 `64 × (1 + 升级件倍率)`。缺席时该混入不加载，桥接仓不实现该可选接口、不注册堆叠升级组件/面板，其余功能照常（静态推断，未实机）。
- 注册了 MI 机壳 `modernenergistics:me_io_hatch_base`、`ev_me_io_hatch_base`、`superconductor_me_io_hatch_base` 供多方块形状/外观使用；两种变体方块加入 `minecraft:mineable/pickaxe` 与 `minecraft:needs_stone_tool` 标签。

### 1.7 NeoForge Hammer 已迁出（0.20.0，0.21.1 延续）

原内置的 **NeoForge Hammer**（MI 锻锤 `forge_hammer` 的 GUI 版）是 **StaTech Industry 2** 的配套模组 **StaTech Companion Mod**（`stcm` 1.0.7，作者 TheStaticVoid，元数据署名 `staitc`）中同名实现的独立移植（旧稿/需求中的“Statech Industry2”为笔误，实指 StaTech Industry 2）。该实现已于 **0.20.0 整体迁出**为独立模组 `neoforge_hammer`（有独立源码仓库与 Release），不再属于本项目的功能；**0.21.1 不包含它**：

- 0.20.0 起（含 0.21.1）的 jar **不包含** `com.compat.meparallel.hammer` 任何类，不注册 Hammer 方块/物品/方块实体/菜单/创造栏/网络负载，也不再含其模型、方块状态、贴图、配方、战利品表、语言键与标签项。
- 升级提示：0.19.5 及更早版本的世界里若已放置 `me_parallel_compat:neoforge_hammer` 方块或持有其物品，直接替换为 0.20.0/0.21.1 前请先回收/打掉；新 jar 不识别旧 Hammer 方块/物品（可能表现为未知方块/物品而丢失）。若需要继续使用 Hammer，请安装当前独立模组 `neoforge_hammer` **0.1.1**（新 ID `neoforge_hammer:neoforge_hammer`，无旧 ID 别名、不自动迁移，旧锤子需重新获取；该独立模组以 **Modern Industrialization 为硬前置**，需同时安装 MI）；`neoforge_hammer` 不可与仍含 Hammer 的旧版 `me_parallel_compat`（0.19.5 及更早）同装，本 0.21.1 已移除 Hammer，可与该独立模组同装。

---

## 2. 安装

1. 准备 Minecraft **1.21.1**、NeoForge **21.1.x**（开发环境对齐 21.1.262）与 Java 21 的客户端/服务端。
2. 安装 §3.1 的必需前置及其自身传递前置；§3.2 的可选前置按需安装（不装也不影响核心加载——静态隔离结论，缺席动态运行未实测）。
3. 把 `me_parallel_compat-0.21.1.jar` 放入客户端与服务端的 `mods/` 目录（含自定义界面/菜单注册，建议双端同时安装同一 jar）。
4. 本模组不包含任何第三方模组的类或资源；运行期不会从 jar 内释放或替换第三方模组文件。

---

## 3. 前置依赖

以下与 `src/main/resources/META-INF/neoforge.mods.toml` 的声明一致（共 15 条：6 required + 9 optional，无重复、无冲突）。

### 3.1 必需（required，6）

| modId | 说明 / 代码中的链接点 | 编译用 jar 版本 |
|---|---|---|
| `neoforge` | 版本区间 `[21.1,)`（开发环境 21.1.262） | NeoForge 21.1.262（moddev 2.0.144 提供） |
| `minecraft` | 版本 `[1.21.1]` | 1.21.1 |
| `modern_industrialization` | 主兼容机器侧：`CrafterComponentMixin` 混入 `CrafterComponent`（继承 `MachineBlockEntity`）；桥接仓 API、`MIEnergyStorage`（编译需 Grand Power 的 `ILongEnergyStorage` 类型） | 2.5.12 |
| `modernenergistics` | 主兼容 ME 侧：`MachineBridge`、`BatchDispatch`；`MIProviderEntity`、`BridgeHatchEntity`、`SingleMachineProvider`、注册入口及多个混入目标 | 1.0.0 |
| `miparallelhatch` | 主兼容并行仓侧：`IParallelCrafterComponent`；`CrafterComponentMixin` 直接链接其接口 | 1.1.12 |
| `ae2` | 版本区间 `[19.2.17,20)`；ME 自身即要求 AE2，且恒载核心混入 `PatternProviderLogicAccessor` 直接混入 AE2 `PatternProviderLogic`，镜像/供应器/桥接能力也直接使用 AE2 API | 19.2.19 |

> AE2 仍为 required：ME 自身元数据声明 AE2 required，且本模组恒载访问器混入 AE2 类；没有 AE2 时 ME 与核心镜像/访问器都不能成立，因此不降为 optional。Grand Power 由 MI 的 required 元数据保证在场；AdvancedAE 自身的传递前置（geckolib、ae2addonlib 等）只在安装 `advanced_ae` 时需要。

### 3.2 可选（optional，9）

| modId | 提供的增强 | 缺席时的隔离方式与行为（静态分析推断） |
|---|---|---|
| `advanced_ae` | AdvancedAE 样板供应器作为镜像上游 | 仅在 `MirrorSync.asMirrorTarget` / `MirrorBindingToolItem.resolveMasterBinding` 中先 `OptionalMods.isLoaded("advanced_ae")` 为真才调用 `AdvancedAeCompat`；`AdvPatternProviderLogicHost` 只出现在 `AdvancedAeCompat` / `AdvancedAeMirrorTarget`。缺席时 AE2 系上游与镜像主体照常，只是不能以 AdvancedAE 供应器为上游/不加载辅助类 |
| `mi_oversize_hatch` | ME 桥接仓的物品堆叠升级（`StackUpgradeComponent`/`StackUpgradeSlotPanel`/`IStackSizeMultiplierUpgradable`） | 拆到独立 `BridgeHatchStackUpgradeMixin`，`OptionalMixinPlugin.shouldApplyMixin` 按 `mi_oversize_hatch` 在场与否决定是否应用；核心 `BridgeHatchEntityMixin` 无任何可选引用、恒载。缺席时仓变体仍注册、档位容量与类型仍由核心混入生效；不实现可选接口、无堆叠升级面板 |
| `tesseract_api` | Tesseract 1.12.23 的 `tickRecipe()` 等价重写，恢复 ME `ModularCrafterMixin` 注入点 | `ModularCrafterTickRecipeMixin` 仅由 `OptionalMixinPlugin` 在 `tesseract_api` 在场时应用；缺席时跳过且不加载该类。主兼容 `CrafterComponentMixin` 不依赖它 |
| `thunderbolt` | `IBatchCraftingProvider` 批量投料接口（供 AE2LT 等调度器调用） | `PatternProviderLogicBatchMixin` 仅由 `OptionalMixinPlugin` 在 `thunderbolt` 在场时应用，接口实现只做委托；算法在无任何可选引用的恒载 `BatchPushCore`。缺席时跳过/不加载该混入，`PatternProviderLogic` 不实现该接口、无批量调度；核心完成修补不受影响 |
| `appflux`（AppliedFlux，真实 modId 不是 `appliedflux`） | 电网感应卡等升级卡经 AE2 `Upgrades` 表动态照抄到镜像件 | 无 import/字节码引用，只查 item id/注册表；缺席仅少这些可装升级卡 |
| `extendedae` | 其样板供应器可作为 AE2 系镜像上游；`extendedae:ex_pattern_provider` 作为升级卡查询的字符串 id | 代码不引用其类，只靠 AE2 `PatternProviderLogicHost` 接口与字符串 id；缺席仅少一个上游/升级卡来源 |
| `ae2lt` | Thunderbolt 批量投料接口的消费方（天枢类批量调度，静态仅知为接口消费方） | 本模组零 `ae2lt` 类引用；只在 `thunderbolt` 同时在场时有批量接口可消费。缺席不影响核心与其它功能 |
| `ae2cs`（AE2 Crystal Science） | 仅资源级：Simple 供应器面板背景贴图、翻译键、合成原料 | 代码零引用；缺席时方块仍注册，但该面板缺背景贴图、该配方无法匹配（静态推断） |
| `pigmeecraft`（Pigmee Craft） | 仅资源级：猪咪供应器面板背景贴图、合成原料 | 代码零引用；缺席时方块仍注册，但该面板缺背景贴图、该配方无法匹配（静态推断） |

补充：

- 旧版元数据中的 `anvilcraft`、`anvilcraft_pigsplus`（已迁往 `skyland_hoetweak` 的历史联动）与 `mimsf`（本模组零引用；`mimsf` 只是 `miparallelhatch` 自己的 optional 伴随）已从本模组依赖移除。
- `thunderbolt` 缺席时即便安装了 `ae2lt`，其自身元数据声明需要 Thunderbolt，且本模组不提供接口实现；只有两者同时在场的环境才可能使用批量投料增强。
- 可选模组缺席时的行为均为**源码/字节码静态隔离结论**，本次没有做任何「缺 optional 启动游戏」的动态运行测试；详见 §5。

### 3.3 可选隔离架构总览（0.21.1）

| 文件 | 类别 | 是否恒载/何时加载 | 链接的可选类型 |
|---|---|---|---|
| `mixin/CrafterComponentMixin.java` | 核心主兼容 | 恒载混入 | 无 |
| `mixin/PatternProviderLogicAccessor.java` | 核心访问器 | 恒载混入 | 无（AE2 为 required） |
| `mixin/BridgeHatchEntityMixin.java` | 核心仓档位化 | 恒载混入 | 无（已剥离 StackUpgrade） |
| `compat/OptionalMods.java` | 可选探测工具 | 恒载 | 无（仅 NeoForge `ModList` + 字符串探测） |
| `compat/OptionalMixinPlugin.java` | Mixin 配置插件 | Mixin 初始化时加载 | 无；只按模组在场/类探测返回 true/false，决定三条可选混入是否应用 |
| `mirror/AdvancedAeCompat.java`、`mirror/AdvancedAeMirrorTarget.java` | AdvancedAE 上游适配 | **仅 `advanced_ae` 在场且核心门控分支命中时**由 JVM 加载 | `AdvPatternProviderLogicHost` |
| `mixin/BridgeHatchStackUpgradeMixin.java` | 仓堆叠升级 | **仅 `mi_oversize_hatch` 在场**时由插件允许应用 | `icu.kudikan.mi_oversize_hatch.*` |
| `mixin/ModularCrafterTickRecipeMixin.java` | Tesseract 版本桥接 | **仅 `tesseract_api` 在场**时由插件允许应用 | `net.swedz.tesseract.neoforge.*`、`AbstractModularCrafterComponent` |
| `mixin/PatternProviderLogicBatchMixin.java` | Thunderbolt 接口适配 | **仅 `thunderbolt` 在场**时由插件允许应用 | `com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider` |
| `batch/BatchPushCore.java` | 批量推送算法本体 | 恒载普通类（无可选引用，Thunderbolt 缺席时无调用方） | 无 |

`me-parallel-compat.mixins.json` 保留 `"required": true`、`"minVersion": "0.8.5"`，新增 `"plugin": "com.compat.meparallel.compat.OptionalMixinPlugin"`；`mixins` 列出 6 条：3 条恒载核心 + 3 条由插件按可选前置过滤的增强混入。插件对缺席可选混入返回 `false` 是主动跳过的正常路径，不构成混入失败（静态设计；真实 Mixin 环境缺席运行未测）。

---

## 4. 从源码构建

环境：**JDK 21**（`build.gradle` 用 toolchain 21；Gradle wrapper 为 9.2.1，settings 里配置了 foojay 工具链解析）。项目自带 `gradlew` / `gradlew.bat` 与 `gradle/wrapper/gradle-wrapper.jar`。

```bat
rem Windows
gradlew.bat build
```

```sh
# Linux / macOS
./gradlew build
```

产物：**`build/libs/me_parallel_compat-0.21.1.jar`**（版本来自 `gradle.properties` 的 `mod_version`，经 `processResources` 展开进嵌入式 `META-INF/neoforge.mods.toml`，并写入 `MANIFEST.MF` 的 `Implementation-Version` / `Implementation-Vendor` 等字段）。

### 4.1 第三方 jar 不随仓库分发

**仓库不包含任何第三方 libs jar**（`libs/*.jar` 已写入 `.gitignore`）。首次构建前请自备第三方前置并按 [`libs/README.md`](libs/README.md) 的文件名放入 `libs/`。实际参与编译的 `compileOnly` 文件共 **9 个**（`compileOnly` 只表示编译期需要，**不等于运行时必需**；运行时必需性以 `neoforge.mods.toml` 为准）：

```
libs/mi.jar                (Modern Industrialization 2.5.12)            [运行时 required]
libs/me.jar                (Modern Energistics 1.0.0)                    [运行时 required]
libs/parallel.jar          (miparallelhatch 1.1.12)                      [运行时 required]
libs/ae2.jar               (Applied Energistics 2 19.2.19)             [运行时 required]
libs/advancedae.jar        (AdvancedAE 1.6.12)                           [仅供编译可选 AdvancedAE 上游适配；运行时 optional]
libs/mi_oversize_hatch.jar (mi_oversize_hatch 1.0.4)                     [仅供编译可选堆叠升级混入；运行时 optional]
libs/tesseract_api.jar     (Tesseract API 1.12.23)                       [仅供编译可选 Tesseract 混入；运行时 optional]
libs/thunderbolt.jar       (Thunderbolt Core 2.0.3)                      [仅供编译可选批量接口混入；运行时 optional]
libs/GrandPower.jar        (Grand Power 3.0.0；MI 的必需传递前置，MIEnergyStorage 继承其 ILongEnergyStorage，编译需要)
```

- 以上 jar 仅用于编译（`compileOnly`），不会打进本模组 jar。由于源码仍包含可选增强代码（AdvancedAE 适配类、三条可选混入），编译整个工程仍需要表中全部 9 个 jar；但运行期 `advancedae`/`mi_oversize_hatch`/`tesseract_api`/`thunderbolt` 是 optional，可缺席。
- 关于 Grand Power：本模组源码没有直接 `import` 它的类，但 `HatchVariants` 的 `MIEnergyStorage.NoExtract` 匿名实现需要 javac 解析其父接口 `dev.technici4n.grandpower.api.ILongEnergyStorage`；实际构建验证缺少 `libs/GrandPower.jar` 时 `compileJava` 会报「无法访问 ILongEnergyStorage」。运行期它由 MI 自己的必需依赖保证在场，所以元数据不重复声明 `grandpower`。
- `appflux`、`extendedae`、`ae2lt`、`ae2cs`、`pigmeecraft` 不是编译输入，不需要放进 `libs/` 才能构建。
- 构建脚本细节：`settings.gradle` / `build.gradle` 为应对直连限制，把 `maven.neoforged.net` 映射到 NeoForged 官方 CDN 镜像 `neoforged.forgecdn.net`；`gradle-wrapper.properties` 的 Gradle 发行版下载指向腾讯云镜像。若你的网络环境不同，可按需调整这些地址。仅 `META-INF/neoforge.mods.toml` 做占位符展开，其它资源原样复制。

### 4.2 目录结构

```
src/main/java/com/compat/meparallel/
├── MeParallelCompat.java                 # @Mod 主类：事件、镜像/供应器/仓变体（ME+AE2 必需，始终注册）
├── batch/
│   └── BatchPushCore.java                # Thunderbolt 批量容量/推送算法本体（恒载、无可选类型引用）
├── compat/
│   ├── OptionalMods.java                 # 可选前置探测（ModList + 类存在回退，无可选类型引用）
│   └── OptionalMixinPlugin.java          # MixinConfigPlugin：按可选前置过滤 3 条增强混入
├── hatch/
│   ├── HatchVariants.java                # EV / 超导压 ME I/O 仓注册与容量/档位表
│   ├── EvBridgeHatchBlock.java / EvBridgeHatchEntity.java
│   └── SuperconductorBridgeHatchBlock.java / SuperconductorBridgeHatchEntity.java
├── mirror/
│   ├── MirrorProviders.java              # 单档镜像件 + 绑定工具注册；升级卡照抄；访问器自检
│   ├── MirrorMIProviderEntity.java       # 镜像件实体：继承 ME 的 MIProviderEntity，打开上游界面
│   ├── MirrorLogic.java                  # AE2 样板逻辑：0 槽 + 虚拟样板 + 优先级委托
│   ├── MirrorPatternCache.java           # 静默刷新缓存；仅真实变化时才通知网络
│   ├── MirrorSync.java                   # 绑定持久化、10 tick 周期同步、上游解析（AE2 始终；AdvancedAE 可选门控）
│   ├── MirrorTarget.java                 # 恒载上游抽象：仅 AE2 系 PatternProviderLogicHost / Ae2Host
│   ├── AdvancedAeCompat.java / AdvancedAeMirrorTarget.java  # 可选 AdvancedAE 上游隔离适配（仅在场时加载）
│   ├── MasterLocation.java               # 上游坐标（维度 + 坐标 + 可选部件面）
│   ├── MirrorBindingToolItem.java        # 绑定工具（AE2 系始终；AdvancedAE 由门控调用可选适配）
│   ├── MirrorProvider.java               # 标记接口（绑定工具 / 拒绝链式镜像）
│   └── MirrorLogicHost.java              # 逻辑侧出口
├── mixin/
│   ├── CrafterComponentMixin.java        # [恒载核心] 并行仓批量完成通知补偿 + 断料兜底
│   ├── PatternProviderLogicAccessor.java # [恒载核心] 访问 AE2 patterns / patternInputs
│   ├── BridgeHatchEntityMixin.java       # [恒载核心] 仓变体容量/类型（无可选引用）
│   ├── BridgeHatchStackUpgradeMixin.java # [可选 mi_oversize_hatch] 堆叠升级组件/面板/接口
│   ├── ModularCrafterTickRecipeMixin.java# [可选 tesseract_api] 1.12.23 tickRecipe 等价重写
│   └── PatternProviderLogicBatchMixin.java # [可选 thunderbolt] IBatchCraftingProvider 接口委托
└── providers/
    ├── MIProviderVariants.java           # Simple / Pigmee 两个供应器注册
    ├── SimpleMIProviderEntity.java / SimpleMIProviderMenu.java
    └── PigmeeMIProviderEntity.java / PigmeeMIProviderMenu.java / PigmeeMIProviderScreen.java
resources/
├── META-INF/neoforge.mods.toml           # 元数据与依赖（占位符构建时展开）
├── me-parallel-compat.mixins.json        # 混入配置（required=true，plugin 过滤可选混入）
├── assets/ae2/screens/                   # Simple / Pigmee 面板样式 JSON
├── assets/me_parallel_compat/            # 语言文件 + Pigmee/Simple 供应器的模型贴图（其余方块状态、模型、贴图在 modernenergistics 命名空间）
├── assets/modernenergistics/             # 镜像/Simple/Pigmee/仓变体的方块状态、模型、贴图、机壳模型
└── data/                                 # 配方、战利品表、方块标签
```

命名空间说明：方块/物品的注册 id 与配套模型放在 `assets/modernenergistics/` 与 `data/modernenergistics/`（跟随 id 命名空间）；语言文件放在本模组自己的 `assets/me_parallel_compat/lang/`；AE2 面板样式固定放 `assets/ae2/screens/`。`tools/make_textures.ps1` 是早期四档时期的贴图生成脚本（历史开发工具，不参与构建、不打进 jar，且与当前单档资源不一一对应）。

---

## 5. 验证边界（务必阅读）

- **0.21.1 实际完成的验证**：`mc_gradle build` 成功；ZIP、嵌入 TOML（6 required + 9 optional）、`javap`/常量池与离线探针复核；携带完整整合包和全部 optional 做官方离线启动，返回 `loaded`。KubeJS startup 122/122、client 14/14、server 160/160；me_parallel 注册、镜像供应器、升级卡继承与 server starting 日志在场；Hammer 0.1.1 日志确认直接使用必需的 MI `forge_hammer` 配方；未再出现 `MixinTargetAlreadyLoadedException`。整份日志仍含其他模组的既有噪声和旧锤子存档残留，不是全日志零错误。
- **0.21.0 的失败记录与修正**：0.21.0 首次真实启动因 `OptionalMods.isPresent` 使用 `Class.forName` 提前加载 Tesseract 目标类，触发第三方访问器混入 `MixinTargetAlreadyLoadedException`。该构建未发布；0.21.1 仅用 `ClassLoader.getResource` 检查 `.class` 条目，不定义、不链接目标类。复验的是全部 optional 在场环境。
- **仍未动态验证**：没有在缺少 AdvancedAE、mi_oversize_hatch、Tesseract API 或 Thunderbolt 的独立环境中启动游戏；这些缺席场景只有静态/离线 JVM 隔离证据，不能称为实机通过。手动玩法、GUI、批量调度和旧档迁移仍待人工验收。
- 未做玩家手动实机验收：并行补偿、批量投料、镜像绑定/解绑/上游界面、Simple 与 Pigmee 面板、EV/超导压仓的容量与 GUI、堆叠升级等游戏内功能与界面观感仍待人工确认；未做旧存档升级实机测试。
- 升级 Tesseract API / ME / AE2 / MI / Thunderbolt / mi_oversize_hatch 后，混入目标与 ABI 都可能变化，需要重新验证对应混入与适配器；本版 0.21.1 的隔离结论只针对本次构建所依赖的版本组合与源码。

---

## 6. 问题反馈与许可

- **问题反馈**：请通过本项目源码托管仓库的 Issue 渠道反馈（若你拿到的是离线副本，请联系该副本的分发者；本文档不列出未经确认的远程地址）。
- **许可**：**All Rights Reserved（保留所有权利）**。
  - 本仓库公开源码仅用于构建审阅、协作与问题定位，**不构成**对再分发、上传、商业发布或创作衍生分发物的许可；未获作者明确许可，请勿将源码或构建产物重新发布到其它站点、整合包仓库或分发渠道。
  - 第三方模组（Modern Industrialization、Modern Energistics、Applied Energistics 2、AdvancedAE、Tesseract API、Thunderbolt、miparallelhatch、mi_oversize_hatch、AppliedFlux、ExtendedAE、AE2LT、AE2 Crystal Science、Pigmee Craft、Grand Power 等）的类、贴图、名称及 jar 归各自作者所有，本项目不包含也不授予其任何权利；构建时需自行从各自官方渠道获取。
  - 原 NeoForge Hammer 来源于整合包 StaTech Industry 2 的配套模组 StaTech Companion Mod（`stcm` 1.0.7，作者 TheStaticVoid，元数据署名 `staitc`）的独立移植（旧稿“Statech”为笔误，实指 StaTech）；其相关权利归原属作者，该部分已自本项目迁出至独立模组 `neoforge_hammer`。
