package com.compat.meparallel.providers;

import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.menu.locator.MenuHostLocator;
import net.minecraft.world.entity.player.Player;
import dev.mehdi.modernenergistics.block.MIProviderEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 猪咪 MI 样板供应器。
 *
 * <p>同样继承 modern-energistics 的 {@link MIProviderEntity}，样板槽数量取 ae2lt
 * 猪咪样板供应器的 3 个。猪咪那套「产物回网络 / 待派发缓存」是它自己的自定义逻辑，
 * 这里不复制；行为等同普通的 3 槽 MI 样板供应器。
 */
public class PigmeeMIProviderEntity extends MIProviderEntity {

    public static final int PATTERN_SLOTS = 3;

    public PigmeeMIProviderEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected PatternProviderLogic createLogic() {
        return new PatternProviderLogic(getMainNode(), this, PATTERN_SLOTS);
    }

    /** 右键打开猪咪样板供应器的面板（样式见 assets/ae2/screens/pigmee_mi_provider_menu.json）。 */
    @Override
    public void openMenu(Player player, MenuHostLocator locator) {
        appeng.menu.MenuOpener.open(ProviderMenus.PIGMEE_MENU.get(), player, locator);
    }

    public static void serverTick(PigmeeMIProviderEntity provider) {
        provider.bridgeTick();
    }
}
