# ME Parallel Compat

面向 **Minecraft 1.21.1 / NeoForge 21.1.x（Java 21）** 的兼容与桥接模组，modId **`me_parallel_compat`**。
它把 **Modern Industrialization（MI）**、**miparallelhatch（并行控制仓）**、**Modern Energistics（ME）** 与
**Applied Energistics 2（AE2）** 之间的几处衔接补齐，并补充 ME 的样板供应器与大型 ME 仓变体。

当前版本：**0.20.0**（作者：Cloud-Player-Beast；许可证：All Rights Reserved）。

> **0.20.0 的重要变更**：原先内置的 **NeoForge Hammer 已整体迁出本模组**（实现、注册、菜单/网络包、贴图、模型、配方、战利品表、语言键与标签项均已从本工程与 jar 中移除），后续由独立模组承接。
> 同时本版修正了依赖元数据并更新版本号，故不再沿用 0.19.5 的版本号与文件名。

---

## 1. 功能

### 1.1 并行控制仓 × Modern Energistics：批量完成通知修补

- **`CrafterComponentMixin`**（注入 MI 的 `CrafterComponent.tickRecipe`）：
  - MI 机器装了 `miparallelhatch` 并行仓时，一批并行 `N` 份只触发一次配方完成回调，而 ME 的批量锁账本期望收到 `N` 次 `completed()`，导致欠账后锁不解、供应器停止投料。
  - 补丁记录运行期间见过的最大并行数，批次完成时补发 `N−1` 次完成通知；并带「连续 40 tick 无活跃配方而锁仍忙」的断料兜底，把锁结账到 0 让 ME 重新推料。
  - 只在检测到并行数大于 1 的并行机器上生效；普通机器不介入。
- **`ModularCrafterTickRecipeMixin`**（混入 Tesseract API 的 `AbstractModularCrafterComponent`，priority 100，`@Overwrite tickRecipe`）：
  - Tesseract API 1.12.23 把 `clearLocks()` 移进了 `resetFinishedState()`，使 ME 1.0.0 的 `ModularCrafterMixin` 注入点消失（0/1 注入失败）。
  - 本补丁提供与 1.12.23 反编译逻辑等价的 `tickRecipe()`，仅将 `resetFinishedState()` 原地展开，让 `clearLocks()` 调用点回到 `tickRecipe()` 中，供 ME 的混入重新注入。批处理账本在「做完的下一个 tick 开头」结账，比原来晚 1 tick。
  - **升级 Tesseract API 后必须重新对比此文件**；若上游自行把 `clearLocks()` 移回 `tickRecipe()`，应移除本混入。

### 1.2 AE2LT / Thunderbolt 批量投料兼容

- **`PatternProviderLogicBatchMixin`** 把 Thunderbolt 的 `IBatchCraftingProvider` 织入 AE2 的 `PatternProviderLogic`，只对 `modernenergistics:` 命名空间下的 MI 样板供应器报告容量与执行批量推送。
- `getBatchCapacity`：目标机器空闲且输出已清空时报告可批量，否则报告 0，避免 AE2LT 白抽一大批材料。
- `pushBatch`：借助 ME 的 `BatchDispatch` 线程上下文与 `SingleMachineProvider.fits` 纯模拟探测，用指数探测 + 二分求当前最多能塞入的份数，再执行一次真实推送；按 Thunderbolt 约定返回「没塞进去的份数」= `copies − accepted`。
- 需要 **Thunderbolt**（直接实现的接口所在库）。**AE2LT** 是这套批量接口的消费方：装了 AE2LT（或其它调用该接口的调度器）时生效；不装 AE2LT 不会导致本模组缺类，只是没有批量调度器调用它。

### 1.3 镜像 MI 样板供应器（单档）与绑定工具

注册 id（沿用 ME 注册入口，位于 `modernenergistics:` 命名空间并进入 ME 的创造模式标签页）：

- `modernenergistics:mirror_mi_pattern_provider` —— 镜像 MI 样板供应器，**只有一档**；
- `modernenergistics:mirror_mi_binding_tool` —— 镜像样板绑定工具（铁锭 ×4 + 比较器合成）。

行为（以源码为准）：

| 方面 | 行为 |
|---|---|
| 样板来源 | 每次查询时从已绑定的上游 **现取**，镜像件自身逻辑仓固定 **0 个样板槽**，只把上游 `IPatternDetails` 实例缓存在内存表里，不复制、不落地样板物品 |
| 推料能力 | 继承 ME 的 `MIProviderEntity`：批量下单、只推相邻 MI 机器/桥接仓、产物回流等沿用 ME 逻辑 |
| 右键镜像件 | 打开**上游自己的界面**（AE2 系或 AdvancedAE 上游）；未绑定或上游不可用时只给提示 |
| 上游类型 | AE2 系样板供应器（AE2 / ExtendedAE / ME 的方块或线缆部件，走 `PatternProviderLogicHost`）与 AdvancedAE 样板供应器（`AdvPatternProviderLogicHost`） |
| 优先级 | `getPriority()` 读取时直接委托给上游，上游修改立即生效 |
| 配置同步 | 每 10 tick 把上游 `IConfigManager` 中镜像件也支持的设置（如阻断模式、终端可见性、配方锁等）同步过来 |
| 样板跟随 | 每 10 tick 重算；只有样板集合真的变化时才 `requestUpdate` 通知网络（避免查询路径递归导致 `StackOverflowError`） |
| 解除绑定 | 潜行 + 右键镜像件：解绑并清空本地样板表；上游被拆或区块卸载时也会清空样板快照，待上游恢复后自动重新同步 |
| 终端 | `isVisibleInTerminal() = false`（它没有自己的样板，不参与样板访问终端列表） |
| 链式镜像 | 拒绝把另一个镜像件当作上游 |

绑定工具用法：

1. **右键**任意可作上游的样板供应器 → 记为上游（消息提示坐标）。
2. **右键**镜像件 → 绑定；上游区块未加载时提示稍后自动同步。
3. 之后**右键镜像件**即打开上游界面；**潜行 + 右键镜像件**解绑；**潜行 + 右键空气**清除工具里记的上游。
4. 对非镜像件潜行右键一律交还给方块（让 ME 的 MI 样板供应器仍可用潜行右键切换「锁住配方 / 保超频进度」）。

升级卡：在 common setup 之后遍历所有物品，查询 AE2 `Upgrades` 表里这些上游可安装的卡数
（`ae2:pattern_provider`、`extendedae:ex_pattern_provider`、`advanced_ae:small_adv_pattern_provider`、`advanced_ae:adv_pattern_provider`，不存在的 id 自动跳过），照抄到镜像件上。因此 AppliedFlux 的电网感应卡等第三方升级卡会通过 AE2 的注册表被动态带过来，代码不直接引用 AppliedFlux 的类。

> 依赖提示：AdvancedAE 在此功能里被**直接链接**（`AdvPatternProviderLogicHost` 出现在 `MirrorTarget`、`MirrorSync`、`MirrorBindingToolItem` 的签名/`instanceof`/重载中，没有反射回退），所以 `advanced_ae` 在元数据里是**必需**前置，不是可选前置。

### 1.4 Simple 与 Pigmee MI 样板供应器

同样是借 ME 注册入口注册在 `modernenergistics:` 命名空间的独立方块，均继承 ME 的 `MIProviderEntity`（保留桥接/回流逻辑），只是样板槽数与面板不同：

| id | 槽数 | 面板/样式 | 合成（无序） |
|---|---|---|---|
| `modernenergistics:simple_mi_pattern_provider`（初级 MI 样板供应器） | 5 | 复用 AE2 `PatternProviderMenu`；样式 `assets/ae2/screens/simple_mi_provider_menu.json`，背景贴图与两个标签键取自 **ae2cs** | `modernenergistics:mi_pattern_provider` + `ae2cs:simple_pattern_provider` + `modern_industrialization:analog_circuit` |
| `modernenergistics:pigmee_mi_pattern_provider`（猪咪 MI 样板供应器） | 3 | 自建 `PigmeeMIProviderMenu` / `PigmeeMIProviderScreen`；样式 `assets/ae2/screens/pigmee_mi_provider_menu.json`，背景贴图取自 **pigmeecraft** | `modernenergistics:mi_pattern_provider` + `pigmeecraft:pigmee_pattern_provider` + `modern_industrialization:digital_circuit` |

两者的菜单类型注册在本模组命名空间（`me_parallel_compat:simple_mi_provider_menu`、`me_parallel_compat:pigmee_mi_provider_menu`）。
`ae2cs` 与 `pigmeecraft` 只被资源文件（面板样式贴图/翻译键、配方原料）引用，代码不引用其类：缺席时方块本身仍会注册，但对应面板会缺背景贴图、对应配方因原料不存在而无法匹配/加载（静态推断，未做缺席实机测试）。

### 1.5 EV / 超导压 ME 输入输出桥接仓（ME I/O Hatch 变体）

在 `modernenergistics:` 命名空间下新增两种大型桥接仓，复用 ME 的 `BridgeHatchEntity` 全套桥接逻辑（物品/流体/能量、配方锁、产物回流等）：

| id | 档位 | 能量缓存（600 × 档位 EU） | 每个流体槽容量 | 合成（有序） |
|---|---|---|---|---|
| `modernenergistics:ev_me_io_hatch`（超高压 ME 输入/输出仓） | EV（8192 EU） | 4,915,200 EU | 4,096,000 mB | `CHC / HIH / CHC`：`modern_industrialization:annealed_copper_cable` ×4 + `highly_advanced_machine_hull` ×4 + `modernenergistics:me_io_hatch` ×1 |
| `modernenergistics:superconductor_me_io_hatch`（超导压 ME 输入/输出仓） | SUPERCONDUCTOR（128,000,000 EU） | 76,800,000,000 EU | 16,384,000 mB | `CHC / HIH / CHC`：`modern_industrialization:superconductor_cable` ×4 + `quantum_machine_hull` ×4 + `modernenergistics:me_io_hatch` ×1 |

- **`BridgeHatchEntityMixin`** 在 ME 桥接仓构造时按实际子类改写能量缓存、流体槽容量与方块实体类型；ME 原生基础仓 `modernenergistics:me_io_hatch` 保持原值（600 × HV 1024 = 614,400 EU，流体槽 1,024,000 mB）。
- 为变体注册了独立的 `EnergyApi.SIDED`（可接收，连接档位按变体档位判断）、`AECapabilities.CRAFTING_MACHINE`、物品与流体能力。
- **物品堆叠升级（`mi_oversize_hatch`）**：混入给桥接仓（含变体）注册 `StackUpgradeComponent` 与 GUI 面板 `StackUpgradeSlotPanel`，并实现 `IStackSizeMultiplierUpgradable`，升级件变化时把 MI 物品槽单格上限从 64 提到 `64 × (1 + 升级件倍率)`。
- 注册了 MI 机壳 `modernenergistics:me_io_hatch_base`、`ev_me_io_hatch_base`、`superconductor_me_io_hatch_base` 供多方块形状/外观使用；两种变体方块加入 `minecraft:mineable/pickaxe` 与 `minecraft:needs_stone_tool` 标签。

### 1.6 NeoForge Hammer 已迁出（0.20.0）

原内置的 **NeoForge Hammer**（MI 锻锤 `forge_hammer` 的 GUI 版）是 **StaTech Industry 2** 的配套模组 **StaTech Companion Mod**（`stcm` 1.0.7，作者 TheStaticVoid，元数据署名 `staitc`）中同名实现的独立移植（旧稿/需求中的“Statech Industry2”为笔误，实指 StaTech Industry 2）。该实现已于 **0.20.0 整体迁出**为独立模组 `neoforge_hammer`（有独立源码仓库与 Release），不再属于本项目的功能：

- 0.20.0 的 jar **不包含** `com.compat.meparallel.hammer` 任何类，不注册 Hammer 方块/物品/方块实体/菜单/创造栏/网络负载，也不再含其模型、方块状态、贴图、配方、战利品表、语言键与标签项。
- 升级提示：0.19.5 及更早版本的世界里若已放置 `me_parallel_compat:neoforge_hammer` 方块或持有其物品，直接替换为 0.20.0 前请先回收/打掉；新 jar 不识别旧 Hammer 方块/物品（可能表现为未知方块/物品而丢失）。若需要继续使用 Hammer，请安装独立模组 `neoforge_hammer` 0.1.0（新 ID `neoforge_hammer:neoforge_hammer`，无旧 ID 别名、不自动迁移，旧锤子需重新获取）；`neoforge_hammer` 不可与仍含 Hammer 的旧版 `me_parallel_compat`（0.19.5 及更早）同装，本 0.20.0 已移除 Hammer，可与该独立模组同装。

---

## 2. 安装

1. 准备 Minecraft **1.21.1**、NeoForge **21.1.x**（开发环境对齐 21.1.262）与 Java 21 的客户端/服务端。
2. 安装第 3 节列出的必需前置及它们的传递前置。
3. 把 `me_parallel_compat-0.20.0.jar` 放入客户端与服务端的 `mods/` 目录（含自定义界面/菜单注册，建议双端同时安装同一 jar）。
4. 本模组不包含任何第三方模组的类或资源；运行期不会从 jar 内释放或替换第三方模组文件。

---

## 3. 前置依赖

以下与 `src/main/resources/META-INF/neoforge.mods.toml` 的声明一致。

### 3.1 必需（required）

| modId | 说明 / 代码中的硬链接点 | 编译用 jar 版本 |
|---|---|---|
| `neoforge` | 版本区间 `[21.1,)`（开发环境 21.1.262） | NeoForge 21.1.262（moddev 2.0.144 提供） |
| `minecraft` | 版本 `[1.21.1]` | 1.21.1 |
| `modern_industrialization` | MI 机器/配方/仓 API；`CrafterComponentMixin` 混入 `CrafterComponent`，锤子迁出后仍大量使用 MI 类 | 2.5.12 |
| `modernenergistics` | `MIProviderEntity`、`BridgeHatchEntity`、`BatchDispatch`、`MachineBridge`、`SingleMachineProvider`、注册入口；多个混入目标 | 1.0.0 |
| `miparallelhatch` | `IParallelCrafterComponent`；`CrafterComponentMixin` 直接引用 | 1.1.12 |
| `ae2` | 版本区间 `[19.2.17,20)`；`PatternProviderLogic` 继承与混入（含 `patterns`/`patternInputs` 访问器、批量混入）、菜单/升级表 API | 19.2.19 |
| `mi_oversize_hatch` | `StackUpgradeComponent`、`StackUpgradeSlotPanel`、`IStackSizeMultiplierUpgradable`、`IItemStackMultiplierAccessor`；`BridgeHatchEntityMixin` 直接实现其接口 | 1.0.4 |
| `advanced_ae` | `AdvPatternProviderLogicHost`：绑定工具、镜像同步/上游适配直接 `instanceof`/重载调用，无反射回退 | 1.6.12 |
| `tesseract_api` | `ModularCrafterTickRecipeMixin` 的混入目标 `AbstractModularCrafterComponent` 与 `MIHooks` 等；mixin 配置 `required=true` | 1.12.23 |
| `thunderbolt` | `com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider`：`PatternProviderLogicBatchMixin` 在 AE2 目标类上无条件实现该接口 | 2.0.3 |

> `advanced_ae`、`tesseract_api`、`thunderbolt` 是本次审计后按真实链接补正为 **required** 的：旧元数据把前两者写成 optional 且完全没声明 `thunderbolt`，与源码不符。以上只是直接前置；各前置自身的传递依赖（例如 MI 的 GrandPower、AdvancedAE 的 geckolib / ae2addonlib 等）由对应模组自己的元数据声明，需一并安装。

### 3.2 可选（optional）

| modId | 作用 | 缺席时（静态分析推断） |
|---|---|---|
| `appflux`（AppliedFlux，注意不是 `appliedflux`） | 电网感应卡等升级卡经 AE2 `Upgrades` 表被动态照抄到镜像件；代码不引用其类 | 仅少了这些升级卡可装 |
| `extendedae` | 其样板供应器可作为镜像上游；`extendedae:ex_pattern_provider` 作为升级卡查询来源的字符串 id | 少一个上游/升级卡来源，其余照常 |
| `ae2lt` | Thunderbolt 批量投料接口的消费方；代码不引用 `ae2lt` 的类 | 没有 AE2LT 调度器调用批量接口，其余照常 |
| `ae2cs`（AE2 Crystal Science） | 仅资源级：Simple 供应器面板背景贴图、翻译键、合成原料 | 方块仍在，但该面板缺背景贴图、该配方无法匹配（仅静态推断） |
| `pigmeecraft`（Pigmee Craft） | 仅资源级：猪咪供应器面板背景贴图、合成原料 | 方块仍在，但该面板缺背景贴图、该配方无法匹配（仅静态推断） |

旧版元数据中的 `anvilcraft`、`anvilcraft_pigsplus` 声明是已迁往 `skyland_hoetweak` 的历史联动，本工程既无实现也无资源引用，已删除；`mimsf` 经审计与本模组无任何类/资源/代码引用（`StackUpgradeComponent` 等实际位于 `mi_oversize_hatch`，`mimsf` 只是 `miparallelhatch` 自己的 optional 伴随），也已从本模组依赖与编译清单移除。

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

产物：**`build/libs/me_parallel_compat-0.20.0.jar`**（版本来自 `gradle.properties` 的 `mod_version`，经 `processResources` 展开进嵌入式 `META-INF/neoforge.mods.toml`，并写入 `MANIFEST.MF` 的 `Implementation-Version` / `Implementation-Vendor` 等字段）。

### 4.1 第三方 jar 不随仓库分发

**仓库不包含任何第三方 libs jar**（`libs/*.jar` 已写入 `.gitignore`）。首次构建前请自备第三方前置并按 [`libs/README.md`](libs/README.md) 的文件名放入 `libs/`。实际参与编译的 `compileOnly` 文件共 9 个：

```
libs/mi.jar                (Modern Industrialization 2.5.12)
libs/me.jar                (Modern Energistics 1.0.0)
libs/parallel.jar          (miparallelhatch 1.1.12)
libs/ae2.jar               (Applied Energistics 2 19.2.19)
libs/advancedae.jar        (AdvancedAE 1.6.12)
libs/mi_oversize_hatch.jar (mi_oversize_hatch 1.0.4)
libs/tesseract_api.jar     (Tesseract API 1.12.23)
libs/thunderbolt.jar       (Thunderbolt Core 2.0.3)
libs/GrandPower.jar        (Grand Power 3.0.0；MI 的必需传递前置，MIEnergyStorage 继承其 ILongEnergyStorage，编译需要)
```

- 以上 jar 仅用于编译（`compileOnly`），不会打进本模组 jar。
- 关于 Grand Power：本模组源码没有直接 `import` 它的类，但 `HatchVariants` 的 `MIEnergyStorage.NoExtract` 匿名实现需要 javac 解析其父接口 `dev.technici4n.grandpower.api.ILongEnergyStorage`；实际构建验证缺少 `libs/GrandPower.jar` 时 `compileJava` 会报「无法访问 ILongEnergyStorage」。运行期它由 MI 自己的必需依赖保证在场，所以元数据不重复声明 `grandpower`。
- 运行期 `appflux`、`extendedae`、`ae2lt`、`ae2cs`、`pigmeecraft` 等可选模组的 jar 不是编译输入，不需要放进 `libs/`。
- 构建脚本细节：`settings.gradle` / `build.gradle` 为应对直连受限，把 `maven.neoforged.net` 映射到 NeoForged 官方 CDN 镜像 `neoforged.forgecdn.net`；`gradle-wrapper.properties` 的 Gradle 发行版下载指向腾讯云镜像。若你的网络环境不同，可按需调整这些地址。仅 `META-INF/neoforge.mods.toml` 做占位符展开，其它资源原样复制。

### 4.2 目录结构

```
src/main/java/com/compat/meparallel/
├── MeParallelCompat.java                 # @Mod 主类：注册事件、镜像/供应器/仓变体（条件初始化）
├── hatch/
│   ├── HatchVariants.java                # EV / 超导压 ME I/O 仓注册与容量/档位表
│   ├── EvBridgeHatchBlock.java / EvBridgeHatchEntity.java
│   └── SuperconductorBridgeHatchBlock.java / SuperconductorBridgeHatchEntity.java
├── mirror/
│   ├── MirrorProviders.java              # 单档镜像件 + 绑定工具注册；升级卡照抄；访问器自检
│   ├── MirrorMIProviderEntity.java       # 镜像件实体：继承 ME 的 MIProviderEntity，打开上游界面
│   ├── MirrorLogic.java                  # AE2 样板逻辑：0 槽 + 虚拟样板 + 优先级委托
│   ├── MirrorPatternCache.java           # 静默刷新缓存；仅真实变化时才通知网络
│   ├── MirrorSync.java                   # 绑定关系持久化、10 tick 周期同步、上游解析
│   ├── MirrorTarget.java                 # 上游适配（AE2 系 PatternProviderLogicHost / AdvancedAE）
│   ├── MasterLocation.java               # 上游坐标（维度 + 坐标 + 可选部件面）
│   ├── MirrorBindingToolItem.java        # 绑定工具
│   ├── MirrorProvider.java               # 标记接口（绑定工具 / 拒绝链式镜像）
│   └── MirrorLogicHost.java              # 逻辑侧出口
├── mixin/
│   ├── CrafterComponentMixin.java        # 并行仓批量完成通知补偿 + 断料兜底
│   ├── ModularCrafterTickRecipeMixin.java# Tesseract 1.12.23 tickRecipe 等价重写（恢复 ME 注入点）
│   ├── PatternProviderLogicAccessor.java # 访问 AE2 patterns / patternInputs
│   ├── PatternProviderLogicBatchMixin.java # IBatchCraftingProvider 批量容量/推送
│   └── BridgeHatchEntityMixin.java       # 仓变体容量/类型 + mi_oversize_hatch 堆叠升级
└── providers/
    ├── MIProviderVariants.java           # Simple / Pigmee 两个供应器注册
    ├── SimpleMIProviderEntity.java / SimpleMIProviderMenu.java
    └── PigmeeMIProviderEntity.java / PigmeeMIProviderMenu.java / PigmeeMIProviderScreen.java
resources/
├── META-INF/neoforge.mods.toml           # 元数据与依赖（占位符构建时展开）
├── me-parallel-compat.mixins.json        # 混入配置（required=true）
├── assets/ae2/screens/                   # Simple / Pigmee 面板样式 JSON
├── assets/me_parallel_compat/            # 语言文件 + Pigmee/Simple 供应器的模型贴图（其余方块状态、模型、贴图在 modernenergistics 命名空间）
├── assets/modernenergistics/             # 镜像/Simple/Pigmee/仓变体的方块状态、模型、贴图、机壳模型
└── data/                                 # 配方、战利品表、方块标签
```

命名空间说明：方块/物品的注册 id 与配套模型放在 `assets/modernenergistics/` 与 `data/modernenergistics/`（跟随 id 命名空间）；语言文件放在本模组自己的 `assets/me_parallel_compat/lang/`；AE2 面板样式固定放 `assets/ae2/screens/`。`tools/make_textures.ps1` 是早期四档时期的贴图生成脚本（历史开发工具，不参与构建、不打进 jar，且与当前单档资源不一一对应）。

---

## 5. 验证边界（务必阅读）

- **0.20.0 已验证**：源码静态审计、`gradlew build` 编译构建、新 jar 的 ZIP 完整性/哈希、嵌入式 `neoforge.mods.toml` 与 `MANIFEST.MF` 解析、`javap` 字节码核对关键注册仍在且不再含 Hammer；另有一次整包离线 NeoForge 专用服务端运行到达 `loaded`（`me_parallel_compat` 0.19.5→0.20.0、独立 `neoforge_hammer` 0.1.0 同时加载）。
- **未进行**：未做玩家手动实机验收——并行补偿、批量投料、镜像绑定/解绑/上游界面、Simple 与 Pigmee 面板、EV/超导压仓的容量与 GUI、堆叠升级等游戏内功能与界面观感仍待人工确认；未做「缺席任一前置或可选模组」的运行测试，也未做旧存档升级实机测试（离线测试世界的旧 `me_parallel_compat:neoforge_hammer` 残留只会表现为未知注册项，属预期的破坏性迁移边界）。
- 文中关于「缺席可选模组时其余功能照常」「面板缺背景贴图/配方失效」的表述是依据源码与资源的静态推断，不等于运行验证结论。升级 Tesseract API / ME / AE2 / MI 后，混入目标与 ABI 都可能变化，需要重新验证。
- 0.19.5 及更早版本的历史运行记录不代表 0.20.0 的结果；本版没有沿用旧版本的测试声明。

---

## 6. 问题反馈与许可

- **问题反馈**：请通过本项目源码托管仓库的 Issue 渠道反馈（若你拿到的是离线副本，请联系该副本的分发者；本文档不列出未经确认的远程地址）。
- **许可**：**All Rights Reserved（保留所有权利）**。
  - 本仓库公开源码仅用于构建审阅、协作与问题定位，**不构成**对再分发、上传、商业发布或创作衍生分发物的许可；未获作者明确许可，请勿将源码或构建产物重新发布到其它站点、整合包仓库或分发渠道。
  - 第三方模组（Modern Industrialization、Modern Energistics、Applied Energistics 2、AdvancedAE、Tesseract API、Thunderbolt、miparallelhatch、mi_oversize_hatch、AppliedFlux、ExtendedAE、AE2LT、AE2 Crystal Science、Pigmee Craft 等）的类、贴图、名称及 jar 归各自作者所有，本项目不包含也不授予其任何权利；构建时需自行从各自官方渠道获取。
  - 原 NeoForge Hammer 来源于整合包 StaTech Industry 2 的配套模组 StaTech Companion Mod（`stcm` 1.0.7，作者 TheStaticVoid，元数据署名 `staitc`）的独立移植（旧稿“Statech”为笔误，实指 StaTech）；其相关权利归原属作者，该部分已自本项目迁出至独立模组 `neoforge_hammer`。
