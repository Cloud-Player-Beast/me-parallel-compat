package com.compat.meparallel.compat;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Mixin 配置插件：按可选前置是否在场决定可选混入是否应用。
 *
 * <p>恒载核心混入（{@code CrafterComponentMixin}、{@code PatternProviderLogicAccessor}、
 * 仅依赖必需前置的 {@code BridgeHatchEntityMixin}）始终应用；下列三条仅在对应可选模组
 * 确实在场时应用，缺席时 Mixin 框架不会加载/织入它们：
 * <ul>
 *   <li>{@code BridgeHatchStackUpgradeMixin} → 需要 {@code mi_oversize_hatch}</li>
 *   <li>{@code ModularCrafterTickRecipeMixin} → 需要 {@code tesseract_api}</li>
 *   <li>{@code PatternProviderLogicBatchMixin} → 需要 {@code thunderbolt}</li>
 * </ul>
 *
 * <p>本类位于 {@code com.compat.meparallel.compat}（不是 mixin 包），只引用 Mixin/ASM API
 * 与 {@link OptionalMods}，不链接任何可选模组的类。{@code required=true} 仍可保留：
 * 返回 {@code false} 是插件主动跳过的正常路径，不算混入失败。
 *
 * <p>0.21.1：可选探测只查 class 资源，不调用 {@code Class.forName}；后者会在 Mixin
 * PREPARE 阶段提前定义目标类，导致其他模组的访问器混入失败。
 */
public final class OptionalMixinPlugin implements IMixinConfigPlugin {

    private static final String MIXIN_PACKAGE = "com.compat.meparallel.mixin.";

    private static final String MI_OVERSIZE_PROBE =
            "icu.kudikan.mi_oversize_hatch.util.IStackSizeMultiplierUpgradable";
    private static final String TESSERACT_PROBE =
            "net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent";
    private static final String THUNDERBOLT_PROBE =
            "com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName == null) {
            return true;
        }
        String name = mixinClassName.startsWith(MIXIN_PACKAGE)
                ? mixinClassName.substring(MIXIN_PACKAGE.length())
                : mixinClassName;
        return switch (name) {
            case "BridgeHatchStackUpgradeMixin" ->
                    OptionalMods.isPresent(MI_OVERSIZE_PROBE);
            case "ModularCrafterTickRecipeMixin" ->
                    OptionalMods.isPresent(TESSERACT_PROBE);
            case "PatternProviderLogicBatchMixin" ->
                    OptionalMods.isPresent(THUNDERBOLT_PROBE);
            default -> true;
        };
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
