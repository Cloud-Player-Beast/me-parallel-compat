package com.compat.meparallel.providers;

import com.compat.meparallel.MeParallelCompat;
import dev.mehdi.modernenergistics.ModernEnergistics;
import dev.mehdi.modernenergistics.block.MIProviderBlock;
import net.neoforged.bus.api.IEventBus;

/**
 * 「初级 MI 样板供应器」与「猪咪 MI 样板供应器」的注册。
 *
 * <p>两台都是**独立样板供应器方块**，方块/方块实体/物品统一走 modern-energistics 的
 * {@link ModernEnergistics#provider} 注册入口（与镜像供应器同一套机制）：它会自动完成
 * {@code AEBaseEntityBlock#setBlockEntity}、`IN_WORLD_GRID_NODE_HOST` / `GENERIC_INTERNAL_INV`
 * 能力注册、物品与 BE 的对应关系，并把方块放进 ME 的创造模式标签页。
 *
 * <p>方块 id 因此落在 {@code modernenergistics:} 命名空间：
 * <ul>
 *   <li>{@code modernenergistics:simple_mi_pattern_provider} —— 5 槽，面板背景贴图取自 ae2cs；</li>
 *   <li>{@code modernenergistics:pigmee_mi_pattern_provider} —— 3 槽，面板背景贴图取自 pigmeecraft。</li>
 * </ul>
 */
public final class MIProviderVariants {

    public static final String SIMPLE = "simple_mi_pattern_provider";
    public static final String PIGMEE = "pigmee_mi_pattern_provider";

    private MIProviderVariants() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        ModernEnergistics.provider(
                SIMPLE,
                MIProviderBlock::new,
                SimpleMIProviderEntity.class,
                SimpleMIProviderEntity::new,
                provider -> provider.getLogic().getReturnInv(),
                SimpleMIProviderEntity::serverTick
        );

        ModernEnergistics.provider(
                PIGMEE,
                MIProviderBlock::new,
                PigmeeMIProviderEntity.class,
                PigmeeMIProviderEntity::new,
                provider -> provider.getLogic().getReturnInv(),
                PigmeeMIProviderEntity::serverTick
        );

        MeParallelCompat.LOGGER.info(
                "[me_parallel_compat] 已注册 {}（5 槽，ae2cs 外观）与 {}（3 槽，猪咪外观）",
                SIMPLE, PIGMEE);
    }
}
