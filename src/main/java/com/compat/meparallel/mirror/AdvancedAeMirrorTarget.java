package com.compat.meparallel.mirror;

import appeng.api.crafting.IPatternDetails;
import appeng.api.util.IConfigManager;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogicHost;

/**
 * AdvancedAE 样板供应器作为镜像上游时的适配器。
 *
 * <p>从旧版 {@code MirrorTarget.AdvHost} 原样迁出，行为不变；但独立成类后，只有
 * {@code advanced_ae} 在场且核心通过 {@link AdvancedAeCompat} 调用时才会被加载，
 * 核心 {@link MirrorTarget} 本身不再携带 AdvancedAE 类型引用。
 */
final class AdvancedAeMirrorTarget implements MirrorTarget {

    private final AdvPatternProviderLogicHost host;

    AdvancedAeMirrorTarget(AdvPatternProviderLogicHost host) {
        this.host = host;
    }

    @Override
    public BlockEntity blockEntity() {
        return host.getBlockEntity();
    }

    @Override
    public List<IPatternDetails> availablePatterns() {
        return host.getLogic().getAvailablePatterns();
    }

    @Override
    public IConfigManager config() {
        return host.getLogic().getConfigManager();
    }

    @Override
    public int priority() {
        return host.getPriority();
    }

    @Override
    public void setPriority(int value) {
        host.setPriority(value);
    }

    @Override
    public void refreshPatterns() {
        host.getLogic().updatePatterns();
    }

    @Override
    public void persist() {
        host.saveChanges();
    }

    @Override
    public void openMenu(Player player) {
        host.openMenu(player, MirrorTarget.locatorOf(host, host.getBlockEntity()));
    }
}
