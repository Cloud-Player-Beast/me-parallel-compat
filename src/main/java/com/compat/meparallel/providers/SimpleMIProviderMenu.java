package com.compat.meparallel.providers;

import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

/**
 * 初级 MI 样板供应器的界面。
 *
 * <p>直接继承 AE2 的 {@link PatternProviderMenu}：样板槽/返回槽/优先级/阻断模式等控件全部现成，
 * 界面外观由 {@code assets/ae2/screens/simple_mi_provider_menu.json} 决定（复制自 ae2cs 初级样板供应器）。
 */
public class SimpleMIProviderMenu extends PatternProviderMenu {

    public static MenuType<SimpleMIProviderMenu> TYPE;

    public SimpleMIProviderMenu(int id, Inventory playerInventory, PatternProviderLogicHost host) {
        super(TYPE, id, playerInventory, host);
    }
}
