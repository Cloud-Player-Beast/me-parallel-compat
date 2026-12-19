package com.compat.meparallel.providers;

import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.menu.locator.MenuHostLocator;
import net.minecraft.world.entity.player.Player;
import dev.mehdi.modernenergistics.block.MIProviderEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 初级 MI 样板供应器。
 *
 * <p>继承 modern-energistics 的 {@link MIProviderEntity}（AE 样板供应器 + 把样板输入
 * 直接推进相邻 MI 机器的 CrafterComponent 库存），样板槽数量取 ae2cs「初级样板供应器」的 5 个。
 */
public class SimpleMIProviderEntity extends MIProviderEntity {

    public static final int PATTERN_SLOTS = 5;

    public SimpleMIProviderEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected PatternProviderLogic createLogic() {
        return new PatternProviderLogic(getMainNode(), this, PATTERN_SLOTS);
    }

    /** 右键打开 ae2cs 初级样板供应器的面板（样式见 assets/ae2/screens/simple_mi_provider_menu.json）。 */
    @Override
    public void openMenu(Player player, MenuHostLocator locator) {
        appeng.menu.MenuOpener.open(ProviderMenus.SIMPLE_MENU.get(), player, locator);
    }

    public static void serverTick(SimpleMIProviderEntity provider) {
        provider.bridgeTick();
    }
}
