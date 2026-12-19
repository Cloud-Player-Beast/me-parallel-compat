package com.compat.meparallel.mirror;

import net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogicHost;

/**
 * AdvancedAE 可选联动的隔离薄适配。
 *
 * <p><b>本类直接链接 AdvancedAE 的类型，只能在 {@code advanced_ae} 已加载时调用。</b>
 * 核心类（{@link MirrorSync}、{@link MirrorBindingToolItem} 等）先以
 * {@code OptionalMods.isLoaded("advanced_ae")} 门控，缺席时不会触发本类加载；
 * AE2 原生上游能力不依赖本类。
 */
public final class AdvancedAeCompat {

    private AdvancedAeCompat() {
    }

    /** 若 candidate 是 AdvancedAE 的样板供应器宿主则返回适配器，否则返回 null。 */
    public static MirrorTarget wrapIfAdvanced(Object candidate) {
        if (candidate instanceof AdvPatternProviderLogicHost host) {
            return new AdvancedAeMirrorTarget(host);
        }
        return null;
    }

    /** 仅判断 candidate 是否为 AdvancedAE 的样板供应器宿主；调用前须确认 advanced_ae 在场。 */
    public static boolean isAdvancedHost(Object candidate) {
        return candidate instanceof AdvPatternProviderLogicHost;
    }
}
