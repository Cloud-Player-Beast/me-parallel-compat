package com.compat.meparallel.mirror;

import appeng.api.util.IConfigManager;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.locator.MenuHostLocator;
import appeng.menu.locator.MenuLocators;
import appeng.parts.AEBasePart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 镜像同步所需的“上游宿主能力”抽象。
 *
 * <p>核心始终支持 AE2 系样板供应器（AE2 / ExtendedAE / ME 等走
 * {@link PatternProviderLogicHost} 与 {@code PatternProviderLogic}）。
 *
 * <p>AdvancedAE 的 {@code AdvPatternProviderLogicHost} 是可选上游：其适配器
 * {@link AdvancedAeMirrorTarget} 与入口 {@link AdvancedAeCompat} 独立成类，不带进本接口的
 * 字节码；仅当 {@code advanced_ae} 已加载时由 {@link MirrorSync} / {@link MirrorBindingToolItem}
 * 门控调用。因此 {@code advanced_ae} 缺席时本类、AE2 原生上游与镜像主体均不受影响。
 *
 * <p>注意这里只暴露“可用样板列表”，**不暴露样板库存**：镜像件不保存任何样板物品，
 * 样板是每次现从上游借的（见 {@link MirrorLogic}）。
 */
public interface MirrorTarget {

    BlockEntity blockEntity();

    /** 上游当前可用的样板（AE2 已在内部解码好的对象，直接引用同一批实例）。 */
    java.util.List<appeng.api.crafting.IPatternDetails> availablePatterns();

    IConfigManager config();

    int priority();

    void setPriority(int value);

    /** 重新解析样板（相当于 {@code PatternProviderLogic#updatePatterns()}）。 */
    void refreshPatterns();

    void persist();

    /**
     * 打开**上游自己的界面**。
     *
     * <p>镜像件不提供自己的面板（它 0 样板槽），右键打开的就是上游的界面 ——
     * 这样玩家能直接看到“镜像到底镜像了什么”，而镜像件里始终没有可以取走的样板物品。
     */
    void openMenu(Player player);

    static MirrorTarget of(PatternProviderLogicHost host) {
        return new Ae2Host(host);
    }

    /** 上游的菜单入口：部件走 {@code forPart}，方块实体走 {@code forBlockEntity}。 */
    static MenuHostLocator locatorOf(Object host, BlockEntity blockEntity) {
        if (host instanceof AEBasePart part) {
            return MenuLocators.forPart(part);
        }
        return MenuLocators.forBlockEntity(blockEntity);
    }

    record Ae2Host(PatternProviderLogicHost host) implements MirrorTarget {

        @Override
        public BlockEntity blockEntity() {
            return host.getBlockEntity();
        }

        @Override
        public java.util.List<appeng.api.crafting.IPatternDetails> availablePatterns() {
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
}
