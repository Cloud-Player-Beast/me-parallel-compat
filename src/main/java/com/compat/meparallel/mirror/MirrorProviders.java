package com.compat.meparallel.mirror;

import appeng.api.upgrades.Upgrades;
import appeng.helpers.patternprovider.PatternProviderLogic;
import com.compat.meparallel.MeParallelCompat;
import com.compat.meparallel.mixin.PatternProviderLogicAccessor;
import dev.mehdi.modernenergistics.ModernEnergistics;
import dev.mehdi.modernenergistics.block.MIProviderBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * 注册镜像 MI 样板供应器 + 绑定工具。
 *
 * <p>方块 / 方块实体 / 物品都借 {@link ModernEnergistics#provider} 生成 —— 那是 modern-energistics
 * 自己的注册入口，会一并完成 {@code AEBaseEntityBlock#setBlockEntity} 挂载、
 * {@code AECapabilities.IN_WORLD_GRID_NODE_HOST} 与 {@code GENERIC_INTERNAL_INV} 的能力注册、
 * 方块物品与 BE 的对应关系，并让它们自动出现在 ME 的创造模式标签页里。
 *
 * <p>**只注册一档**：面板来自上游（右键打开上游界面），所以不需要按 AE2 / ExtendedAE /
 * AdvancedAE 分档。
 */
public final class MirrorProviders {

    /** 镜像 MI 样板供应器（唯一一档）。 */
    public static final String MIRROR_PROVIDER = "mirror_mi_pattern_provider";
    /** 绑定工具。 */
    public static final String BINDING_TOOL = "mirror_mi_binding_tool";

    /** 上游种类：镜像件照抄这些供应器能装的升级卡（缺哪个模组就跳过哪个 id）。 */
    private static final String[] UPGRADE_SOURCES = {
            "ae2:pattern_provider",
            "extendedae:ex_pattern_provider",
            "advanced_ae:small_adv_pattern_provider",
            "advanced_ae:adv_pattern_provider",
    };

    private MirrorProviders() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        ModernEnergistics.provider(
                MIRROR_PROVIDER,
                MIProviderBlock::new,
                MirrorMIProviderEntity.class,
                MirrorMIProviderEntity::new,
                provider -> provider.getLogic().getReturnInv(),
                MirrorMIProviderEntity::serverTick
        );

        ModernEnergistics.ITEMS.register(
                BINDING_TOOL,
                () -> new MirrorBindingToolItem(new Item.Properties().stacksTo(1))
        );

        // 升级卡必须在所有模组跑完 common setup 之后再镜像（AppliedFlux 就是在自己的 setup 里
        // 把电网感应卡挂到 ae2:pattern_provider 上的），所以用 enqueueWork 延后。
        modEventBus.addListener(MirrorProviders::onCommonSetup);

        MeParallelCompat.LOGGER.info("[me_parallel_compat] 已注册镜像 MI 样板供应器（单档，面板跟随上游）与绑定工具");
        MeParallelCompat.LOGGER.info("[me_parallel_compat] 虚拟样板访问器：AE2 {}",
                probeAe2Accessor() ? "√" : "×");
    }

    /**
     * 运行时自检：mixin 是否真的把访问器接口织进了目标类。字段名一旦对不上，这里立刻报 ×
     * （而不是等到玩家放下供应器才在日志里刷异常）。
     */
    private static boolean probeAe2Accessor() {
        return PatternProviderLogicAccessor.class.isAssignableFrom(PatternProviderLogic.class);
    }

    // -------------------------------------------------------------- 升级卡

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(MirrorProviders::mirrorUpgrades);
    }

    /**
     * 把上游供应器可装的升级卡（速度卡、红石卡、合成卡、阻断卡、以及 AppliedFlux 的电网感应卡…）
     * 照抄到镜像件上。做法与 modern-energistics 的 {@code ProviderUpgrades} 相同：
     * 遍历所有物品，问 AE2「这张卡能装几个在 ae2:pattern_provider（或扩展/高级档）上」，能装就照抄。
     * 本方法只看 item id，不引用 AppliedFlux / ExtendedAE / AdvancedAE 的类：某个 id 不在场就自然跳过。
     * 注意：镜像功能的上游适配仍直接链接 AdvancedAE 的 AdvPatternProviderLogicHost，
     * 因此 advanced_ae 整体是必需前置（见 neoforge.mods.toml），不是这里的可选升级卡来源。
     */
    private static void mirrorUpgrades() {
        ResourceLocation ownId = ModernEnergistics.id(MIRROR_PROVIDER);
        if (!BuiltInRegistries.ITEM.containsKey(ownId)) {
            return;
        }
        Item own = BuiltInRegistries.ITEM.get(ownId);

        int copied = 0;
        List<String> copiedIds = new ArrayList<>();
        for (Item card : BuiltInRegistries.ITEM) {
            int maximum = 0;
            for (String sourceId : UPGRADE_SOURCES) {
                ResourceLocation key = ResourceLocation.tryParse(sourceId);
                if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) {
                    continue;
                }
                maximum = Math.max(maximum, Upgrades.getMaxInstallable(card, BuiltInRegistries.ITEM.get(key)));
            }

            if (maximum > 0 && Upgrades.getMaxInstallable(card, own) == 0) {
                Upgrades.add(card, own, maximum);
                copied++;
                copiedIds.add(BuiltInRegistries.ITEM.getKey(card) + "x" + maximum);
            }
        }

        MeParallelCompat.LOGGER.info("[me_parallel_compat] {} 继承 {} 张升级卡: {}",
                MIRROR_PROVIDER, copied, copiedIds);
    }
}
