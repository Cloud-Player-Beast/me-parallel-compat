package com.compat.meparallel.mirror;

import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.menu.locator.MenuHostLocator;
import dev.mehdi.modernenergistics.block.MIProviderEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 镜像 MI 样板供应器（唯一一档）。
 *
 * <h2>一句话</h2>
 * 它就是 modern-energistics 的 MI 样板供应器（批量下单 / 只推相邻 MI 机器或桥接仓 / 产物回流全部继承），
 * 但**样板不是自己塞的，而是向上游借的**；右键它打开的是**上游的界面**。
 *
 * <h2>单一档位</h2>
 * 面板来自上游（右键打开上游界面，玩家能直接看见镜像了什么），镜像件本身不需要自己的界面，
 * 所以只有这一个方块、一个逻辑类。
 *
 * <h2>为什么不会刷样板</h2>
 * 逻辑仓固定 0 槽（{@link MirrorLogic} → {@code super(mainNode, host, 0)}），样板只存在于内存里的
 * {@code patterns}/{@code patternInputs} 两张表，面板又是上游的面板 ——
 * 玩家手里永远拿不到任何样板物品，拆机也没有样板可掉。
 */
public class MirrorMIProviderEntity extends MIProviderEntity implements MirrorProvider {

    public MirrorMIProviderEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected PatternProviderLogic createLogic() {
        // 0 样板槽 + 虚拟样板（样板从上游借）
        return new MirrorLogic(this.getMainNode(), this);
    }

    @Override
    public MirrorSync mirror() {
        return ((MirrorLogicHost) this.getLogic()).mirror();
    }

    /**
     * 右键镜像件 = 打开上游的界面（看得见镜像了什么、也改得动上游样板）。
     * 未绑定 / 上游区块没加载时只给提示，不弹一个空面板。
     */
    @Override
    public void openMenu(Player player, MenuHostLocator locator) {
        MirrorTarget upstream = mirror().upstream();
        if (upstream != null) {
            upstream.openMenu(player);
            return;
        }
        if (!player.level().isClientSide()) {
            player.displayClientMessage(
                    Component.translatable("message.me_parallel_compat.mirror.no_target"), true);
        }
    }

    /**
     * 镜像件自己没有样板（样板在上游），出现在样板访问终端里只会是一个空容器 —— 不参与终端列表。
     */
    @Override
    public boolean isVisibleInTerminal() {
        return false;
    }

    public static void serverTick(MirrorMIProviderEntity provider) {
        provider.bridgeTick();
        provider.mirror().tick();
    }
}
