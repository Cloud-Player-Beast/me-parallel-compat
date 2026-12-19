package com.compat.meparallel.providers;

import appeng.api.inventories.InternalInventory;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.slot.RestrictedInputSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

/**
 * 猪咪 MI 样板供应器的界面。
 *
 * <p>3 个样板槽（62/49 起、行内间距 18）、
 * 9 个返回槽（8/113 起）、玩家背包 3×9（147 起）与快捷栏（205）。
 * 面板背景来自 pigmeecraft（style JSON 里直接引用 {@code pigmeecraft:textures/gui/pigmee_pattern_provider.png}）。
 */
public class PigmeeMIProviderMenu extends AEBaseMenu {

    public static MenuType<PigmeeMIProviderMenu> TYPE;

    public PigmeeMIProviderMenu(int id, Inventory playerInventory, PigmeeMIProviderEntity host) {
        super(TYPE, id, playerInventory, host);

        // 3 个样板槽
        InternalInventory patterns = host.getLogic().getPatternInv();
        for (int i = 0; i < 3; i++) {
            RestrictedInputSlot slot = new RestrictedInputSlot(
                    RestrictedInputSlot.PlacableItemType.PROVIDER_PATTERN, patterns, i);
            slot.setIcon(null);
            // 槽位坐标由 AE2 的 style JSON（assets/ae2/screens/pigmee_mi_provider_menu.json）按语义布置，
            // 1.21.1 的 Slot#x/y 是 final，不能在菜单里直接改。
            addSlot(slot, SlotSemantics.ENCODED_PATTERN);
        }

        // 9 个返回槽
        InternalInventory returns = host.getLogic().getReturnInv().createMenuWrapper();
        for (int i = 0; i < 9; i++) {
            addSlot(new AppEngSlot(returns, i), SlotSemantics.STORAGE);
        }

        // 玩家背包（3×9）+ 快捷栏：位置同样由 style JSON 的 PLAYER_INVENTORY / PLAYER_HOTBAR 决定
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(playerInventory, 9 + i, 0, 0), SlotSemantics.PLAYER_INVENTORY);
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(playerInventory, i, 0, 0), SlotSemantics.PLAYER_HOTBAR);
        }
    }
}
