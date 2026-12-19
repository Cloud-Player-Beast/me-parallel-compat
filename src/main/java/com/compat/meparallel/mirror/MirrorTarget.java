package com.compat.meparallel.mirror;

import appeng.api.util.IConfigManager;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.locator.MenuHostLocator;
import appeng.menu.locator.MenuLocators;
import appeng.parts.AEBasePart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogicHost;

/**
 * 镜像同步所需的“宿主能力”抽象。
 *
 * <p>AE2 原生样板供应器和 AdvancedAE 的样板供应器**不共享同一个宿主接口**：
 * <ul>
 *   <li>{@link PatternProviderLogicHost} + {@code PatternProviderLogic}（AE2 / ExtendedAE / modern-energistics 各档）</li>
 *   <li>{@link AdvPatternProviderLogicHost} + {@code AdvPatternProviderLogic}（AdvancedAE）</li>
 * </ul>
 * 两套都有 {@code getAvailablePatterns()/getPriority()/setPriority()/getConfigManager()/updatePatterns()/saveChanges()}
 * 和 {@code openMenu(Player, MenuHostLocator)}，但类型互不相干。镜像逻辑只依赖这些操作，所以抽成这一层。
 *
 * <p>注意这里只暴露“可用样板列表”，**不暴露样板库存**：镜像件不保存任何样板物品，
 * 样板是每次现从上游借的（见 {@link MirrorLogic}）。
 */
public sealed interface MirrorTarget permits MirrorTarget.Ae2Host, MirrorTarget.AdvHost {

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

    static MirrorTarget of(AdvPatternProviderLogicHost host) {
        return new AdvHost(host);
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

    record AdvHost(AdvPatternProviderLogicHost host) implements MirrorTarget {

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
