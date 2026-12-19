package com.compat.meparallel.providers;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 猪咪 MI 样板供应器界面（外观走 assets/ae2/screens/pigmee_mi_provider_menu.json）。 */
public class PigmeeMIProviderScreen extends AEBaseScreen<PigmeeMIProviderMenu> {

    public PigmeeMIProviderScreen(PigmeeMIProviderMenu menu, Inventory playerInventory,
                                  Component title, ScreenStyle style) {
        super(menu, playerInventory, title, style);
    }
}
