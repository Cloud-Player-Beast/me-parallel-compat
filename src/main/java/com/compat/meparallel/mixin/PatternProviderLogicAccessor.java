package com.compat.meparallel.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import appeng.helpers.patternprovider.PatternProviderLogic;
import java.util.List;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 打开 AE2 {@code PatternProviderLogic} 的两个私有样板表。
 *
 * <p>镜像供应器要让样板“虚拟化”：自己不留样板物品，只在 {@code updatePatterns()} 时把上游的
 * {@code IPatternDetails} 塞进这两个表里，这样 AE2 原有的 {@code pushPattern} 判定
 * （{@code patterns.contains(details)}）与阻断判定（{@code patternInputs}）照常工作，
 * 而玩家手里永远拿不到任何样板物品。
 *
 * <p>目标字段在 AE2 19.2.18 里是 {@code private final}，没有公开 API 可写，所以只能开访问器。
 * 字段名一旦变化会在**类加载时**直接报错（不会静默失效）。
 */
@Mixin(value = PatternProviderLogic.class, remap = false)
public interface PatternProviderLogicAccessor {

    @Accessor("patterns")
    List<IPatternDetails> mepa$patterns();

    @Accessor("patternInputs")
    Set<AEKey> mepa$patternInputs();
}
