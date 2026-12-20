# ME Parallel Compat

面向 Minecraft 1.21.1、NeoForge 21.1.x（Java 21）的兼容与增强模组，模组 ID `me_parallel_compat`，当前版本 **0.21.1**，作者 Cloud-Player-Beast。

它的主要用途，是让 `miparallelhatch` 的并行控制仓与现代能量学的样板供应体系在 Modern Industrialization 的机器上配合工作；同时提供多种可直接使用的样板供应器与输入/输出仓变体，并为安装了其它常见附属模组的玩家准备了可选增强。

## 功能

### 并行加工（核心）
- 当 Modern Industrialization 的机器装有 `miparallelhatch` 的并行控制仓，并由现代能量学的样板供应器供料时，一批多份并行加工能够正常完成，供应器会继续投料，不会只做一批就停摆。
- 如果机器中途长时间空转而供料没有继续，本模组会自动让供料恢复。
- 只对以多份并行方式工作的机器生效；普通机器不受影响。

### 批量投料（可选增强，需要 Thunderbolt）
- 安装 Thunderbolt 后，现代能量学的样板供应器可以把多份材料一次性投入一台空闲且输出已清空的 Modern Industrialization 机器，不必一份一份地投。
- 机器忙碌或输出尚未清空时，不会多抽材料。
- 实际发起批量调度的是支持该能力的调度模组；例如同时安装 AE2LT 时，可由 AE2LT 发起一次多份的批量投料。
- 未安装 Thunderbolt 时本项不生效，其它功能不受影响。

### Tesseract API 兼容（可选增强，需要 Tesseract API）
- 安装 Tesseract API（本版对接 1.12.23）后，其模块化合成器可继续与现代能量学的批量合成完成处理配合，避免因 Tesseract API 1.12.23 的改动导致游戏无法启动，或模块化合成器做完一批后无法继续。
- 未安装 Tesseract API 时本项不生效，其它功能不受影响。

### 镜像样板供应器与绑定工具（核心功能）

**镜像样板供应器**（方块 ID `modernenergistics:mirror_mi_pattern_provider`，无序合成：`modernenergistics:mi_pattern_provider` + 玻璃 + 红石）放在机器旁，即可按上游样板向相邻的 Modern Industrialization 机器投料，并像普通样板供应器一样处理产物回流。它的特点是自己没有样板槽：

- 样板内容、优先级以及阻断模式、终端可见性、配方锁等设置都跟随绑定的**上游样板供应器**，上游改动后会自动同步；
- 右键镜像件打开的是上游自己的界面；未绑定或上游不可用时只会给出提示；
- 镜像件不会复制出可拿走的样板物品，也不参与终端里的样板列表；
- 上游被拆除或所在区块卸载后，镜像件会暂停；上游恢复后自动重新同步；
- 可绑定的上游：AE2、ExtendedAE 以及现代能量学自带的样板供应器（方块或线缆部件均可）；安装 AdvancedAE 后，也可绑定 AdvancedAE 的样板供应器。镜像件不能作为另一个镜像件的上游；
- 升级卡：安装 AppliedFlux 后，其电网感应卡等可安装在镜像件上；安装 ExtendedAE 后，其升级卡也可用于镜像件。

**镜像样板绑定工具**（物品 ID `modernenergistics:mirror_mi_binding_tool`，合成：铁锭 ×4 + 比较器 ×1，中心放比较器）：

1. 右键任意可作上游的样板供应器（无需潜行），把它记为上游，聊天栏会提示坐标；
2. 右键镜像样板供应器，把它绑定到刚才选中的上游；上游所在区块尚未加载时会提示稍后自动同步；
3. 绑定后，右键镜像件即可打开上游界面；
4. 潜行 + 右键镜像件：解除绑定，并清空镜像的样板；
5. 潜行 + 右键空气：清除工具中记录的上游。

对非镜像方块潜行右键时，操作会照常交给方块处理——例如现代能量学原生的样板供应器仍可用潜行右键切换“锁定配方（保留超频进度）”。

### 初级与猪咪样板供应器（核心功能）

两种独立的样板供应器方块，像现代能量学自带的样板供应器一样，把样板材料送进相邻的 Modern Industrialization 机器并处理产物回流：

- **初级样板供应器**（`modernenergistics:simple_mi_pattern_provider`）：5 个样板槽，界面为 AE2 Crystal Science 初级样板供应器的外观。无序合成：`modernenergistics:mi_pattern_provider` + `ae2cs:simple_pattern_provider` + `modern_industrialization:analog_circuit`。
- **猪咪样板供应器**（`modernenergistics:pigmee_mi_pattern_provider`）：3 个样板槽，猪咪风格的独立界面。无序合成：`modernenergistics:mi_pattern_provider` + `pigmeecraft:pigmee_pattern_provider` + `modern_industrialization:digital_circuit`。

两者的完整面板外观与合成原料分别来自 AE2 Crystal Science（`ae2cs`）与 Pigmee Craft（`pigmeecraft`）：安装对应模组后即可合成，并正常显示面板背景；未安装时其它功能不受影响。

### 超高压与超导压输入/输出仓（核心功能）

两种容量更大的现代能量学桥接仓，用于多方块机器与现代能量学网络之间的物品、流体与能量交换。它们沿用现代能量学桥接仓的用法，支持产物回流与配方锁，并可接入不高于自身档位的能量线缆或能量来源。

| 名称 | 方块 ID | 能量缓存 | 每个流体槽容量 |
| --- | --- | --- | --- |
| 超高压输入/输出仓 | `modernenergistics:ev_me_io_hatch` | 4,915,200 EU | 4,096,000 mB |
| 超导压输入/输出仓 | `modernenergistics:superconductor_me_io_hatch` | 76,800,000,000 EU | 16,384,000 mB |

合成（有序，3×3）：

- 超高压输入/输出仓：四角 4 × `modern_industrialization:annealed_copper_cable`，四边 4 × `modern_industrialization:highly_advanced_machine_hull`，中心 1 × `modernenergistics:me_io_hatch`。
- 超导压输入/输出仓：四角 4 × `modern_industrialization:superconductor_cable`，四边 4 × `modern_industrialization:quantum_machine_hull`，中心 1 × `modernenergistics:me_io_hatch`。

安装 `mi_oversize_hatch` 后，现代能量学的桥接仓（包括上面两种新仓）还可安装其物品堆叠升级件，把物品槽的单格上限从 64 提高到 64 ×（1 + 升级件倍率）。

## 前置依赖

### 必需前置（缺少任意一项都无法加载或无法正常使用核心功能）

| 前置 | 模组 ID | 版本要求 |
| --- | --- | --- |
| Minecraft | `minecraft` | 1.21.1 |
| NeoForge | `neoforge` | 21.1 系列（`[21.1,)`）；本版基于 21.1.262 构建 |
| Java | — | 21 |
| Modern Industrialization | `modern_industrialization` | 必需；本版基于 2.5.12 构建（未另行限定版本区间） |
| 现代能量学 | `modernenergistics` | 必需；本版基于 1.0.0 构建（未另行限定版本区间） |
| miparallelhatch | `miparallelhatch` | 必需；本版基于 1.1.12 构建（未另行限定版本区间） |
| Applied Energistics 2 | `ae2` | `[19.2.17, 20)`；本版基于 19.2.19 构建 |

上表中 NeoForge 与 Minecraft 的版本区间就是本模组声明的运行要求。另外，Modern Industrialization 自身还要求 Grand Power（本版对接 3.0.0）等前置，安装 Modern Industrialization 时请按其要求一并安装；本模组不重复声明这些传递前置。可选前置各自的传递前置（例如 AdvancedAE 依赖的其它库）同样由对应模组自行声明。

### 可选前置（按需安装，安装后对应增强才生效）

| 可选前置 | 模组 ID | 本版对接版本 | 安装后的用途 |
| --- | --- | --- | --- |
| AdvancedAE | `advanced_ae` | 1.6.12（编译构建） | 可将 AdvancedAE 的样板供应器设为镜像件的上游 |
| mi_oversize_hatch | `mi_oversize_hatch` | 1.0.4（编译构建） | 现代能量学的桥接仓（含本模组两种新仓）可安装物品堆叠升级，提高单格物品堆叠上限 |
| Tesseract API | `tesseract_api` | 1.12.23（编译构建） | 让 Tesseract API 的模块化合成器与现代能量学的批量合成完成处理兼容，避免因版本差异无法启动或无法继续合成 |
| Thunderbolt Core | `thunderbolt` | 2.0.3（编译构建） | 让现代能量学的样板供应器支持批量投料（一次向空闲机器投入多份材料） |
| AppliedFlux | `appflux` | 由对应模组自身决定（本模组未限定版本） | 镜像件可安装 AppliedFlux 的电网感应卡等升级卡 |
| ExtendedAE | `extendedae` | 由对应模组自身决定（本模组未限定版本） | ExtendedAE 的样板供应器可作镜像件的上游；其升级卡也可用于镜像件 |
| AE2LT | `ae2lt` | 由对应模组自身决定（本模组未限定版本） | 与 Thunderbolt 同时安装时，由 AE2LT 的批量调度向现代能量学样板供应器发起一次多份的批量投料 |
| AE2 Crystal Science | `ae2cs` | 由对应模组自身决定（本模组未限定版本） | 为初级样板供应器提供面板外观与合成原料；安装后才能合成该供应器并正常显示面板 |
| Pigmee Craft | `pigmeecraft` | 由对应模组自身决定（本模组未限定版本） | 为猪咪样板供应器提供面板外观与合成原料；安装后才能合成该供应器并正常显示面板 |

对表中未限定版本的模组，本模组不声明具体版本要求，请以对应模组自身的游戏版本与前置要求为准。配合关系：AE2LT 的批量投料需要同时安装 Thunderbolt；AdvancedAE、ExtendedAE 只在安装后作为可选上游出现。

## 安装

1. 准备 Minecraft 1.21.1、NeoForge 21.1.x（本版构建于 21.1.262）与 Java 21 的客户端和服务端。
2. 按上表安装所有必需前置，以及它们自身需要的传递前置。
3. 按需安装可选前置；不安装时只是对应的增强不可用，核心功能照常。
4. 把 `me_parallel_compat-0.21.1.jar` 同时放入客户端与服务端的 `mods/` 文件夹；单人游戏只装在客户端即可。由于新增了界面与菜单，联机时请确保两端使用同一版本的 jar。
5. 本模组不包含任何第三方模组的类或资源，不会替换或改写其它模组的文件。

## 来源与许可

- 作者：Cloud-Player-Beast；模组 ID `me_parallel_compat`；当前版本 0.21.1。
- 许可：**All Rights Reserved（保留所有权利）**。公开源码仅用于构建审阅、协作与问题定位，不构成对再分发、上传、商业发布或创作衍生分发物的许可；未经作者明确许可，请勿重新发布源码或构建产物。
- 第三方模组（Modern Industrialization、现代能量学、Applied Energistics 2、AdvancedAE、Tesseract API、Thunderbolt、miparallelhatch、mi_oversize_hatch、AppliedFlux、ExtendedAE、AE2LT、AE2 Crystal Science、Pigmee Craft、Grand Power 等）的类、贴图、名称与 jar 归各自作者所有；本项目不包含也不授予其任何权利，请从各自官方渠道获取。
- 问题反馈：https://github.com/Cloud-Player-Beast/me-parallel-compat/issues

## 构建（供开发者）

需要 Java 21，仓库自带 Gradle 启动脚本。编译前需按 [libs/README.md](libs/README.md) 自备第三方编译 jar；第三方 jar 不随仓库分发。

## 版本说明

见 [CHANGELOG.md](CHANGELOG.md)。English documentation: [README_EN.md](README_EN.md).
