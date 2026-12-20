# Changelog / 版本说明

## 0.21.1 — 2026-12-19

### 中文

本版本面向 Minecraft 1.21.1、NeoForge 21.1.x（Java 21），主要提供：

- **并行加工**：装有 `miparallelhatch` 并行控制仓的 Modern Industrialization 机器，在现代能量学样板供应器供料下，一批多份并行加工可以正常完成并持续获得供料；中途长时间空转时会自动恢复投料。
- **镜像样板供应器与镜像样板绑定工具**：让一个样板供应器跟随上游供应器的样板与设置；上游支持 AE2、ExtendedAE 及现代能量学自带的样板供应器，安装 AdvancedAE 后也支持其供应器。
- **初级样板供应器**（5 个样板槽）与**猪咪样板供应器**（3 个样板槽）。
- **超高压输入/输出仓**与**超导压输入/输出仓**：能量缓存分别为 4,915,200 EU 与 76,800,000,000 EU，每个流体槽容量分别为 4,096,000 mB 与 16,384,000 mB。
- **可选增强**（安装对应模组后生效）：批量投料（Thunderbolt，实际批量调度如 AE2LT）、Tesseract API 兼容、桥接仓物品堆叠升级（`mi_oversize_hatch`）、镜像件可用 AppliedFlux / ExtendedAE 升级卡、AdvancedAE 作镜像上游、AE2 Crystal Science / Pigmee Craft 面板外观与合成。

必需前置：Minecraft 1.21.1、NeoForge 21.1 系列、Java 21、Modern Industrialization（本版基于 2.5.12 构建）、现代能量学（本版基于 1.0.0 构建）、miparallelhatch（本版基于 1.1.12 构建）、Applied Energistics 2（`[19.2.17, 20)`，本版基于 19.2.19 构建）。可选前置与详细说明见 README。

作者 Cloud-Player-Beast；许可为 All Rights Reserved（保留所有权利）。第三方模组归各自作者所有。

### English

This release targets Minecraft 1.21.1 and NeoForge 21.1.x (Java 21) and provides:

- **Parallel processing**: Modern Industrialization machines with a `miparallelhatch` parallel control hatch, supplied by Modern Energistics pattern providers, complete multi-copy parallel batches correctly and keep receiving materials; if a run sits idle for a long time partway through, supply recovers automatically.
- **Mirror Pattern Provider and Mirror Pattern Binding Tool**: one pattern provider follows its master's patterns and settings. Valid masters are AE2, ExtendedAE and Modern Energistics pattern providers, plus AdvancedAE pattern providers when AdvancedAE is installed.
- **Simple Pattern Provider** (5 pattern slots) and **Pigmee Pattern Provider** (3 pattern slots).
- **EV I/O Hatch** and **Superconductor I/O Hatch**: energy buffers of 4,915,200 EU and 76,800,000,000 EU, with 4,096,000 mB and 16,384,000 mB per fluid slot respectively.
- **Optional enhancements** (active when the matching mod is installed): batch input (Thunderbolt; actual dispatch for example by AE2LT), Tesseract API compatibility, item stack upgrades for bridge hatches (`mi_oversize_hatch`), AppliedFlux / ExtendedAE upgrade cards on the mirror, AdvancedAE as a mirror master, AE2 Crystal Science / Pigmee Craft panel look and crafting.

Required prerequisites: Minecraft 1.21.1, NeoForge 21.1 series, Java 21, Modern Industrialization (built against 2.5.12), Modern Energistics (built against 1.0.0), miparallelhatch (built against 1.1.12) and Applied Energistics 2 (`[19.2.17, 20)`, built against 19.2.19). Optional prerequisites and details are listed in the README.

Author: Cloud-Player-Beast. License: All Rights Reserved. Third-party mods belong to their respective authors.
