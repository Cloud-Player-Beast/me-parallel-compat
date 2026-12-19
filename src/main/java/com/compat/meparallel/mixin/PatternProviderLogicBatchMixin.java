package com.compat.meparallel.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import com.compat.meparallel.batch.BatchPushCore;
import com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 可选混入（仅当 {@code thunderbolt} 在场时由 {@code OptionalMixinPlugin.shouldApplyMixin} 应用）：
 * 让 modern-energistics 的 MI 样板供应器（AE2 的 {@code PatternProviderLogic}）支持
 * AE2LT / Thunderbolt 的批量投料接口。
 *
 * <p>0.21.0 起本类只保留 Thunderbolt 接口实现与委托：容量/推送算法已原样迁到恒载且不含可选
 * 引用的 {@link BatchPushCore}。{@code thunderbolt} 缺席时本类不会被 Mixin 加载或织入，
 * {@code PatternProviderLogic} 不会 implements {@code IBatchCraftingProvider}，也不会缺类；
 * MI 机器与 ME 批量锁的修补由恒载的 {@link CrafterComponentMixin} 独立完成，行为不变。
 */
@Mixin(value = PatternProviderLogic.class, remap = false)
public abstract class PatternProviderLogicBatchMixin implements IBatchCraftingProvider {

    @Shadow
    private PatternProviderLogicHost host;

    @Override
    public long getBatchCapacity(IPatternDetails pattern) {
        return BatchPushCore.getBatchCapacity(host, pattern);
    }

    @Override
    public long pushBatch(IPatternDetails pattern, KeyCounter[] table, long copies) {
        return BatchPushCore.pushBatch(host, (ICraftingProvider) (Object) this, pattern, table, copies);
    }
}
