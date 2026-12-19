package com.compat.meparallel.providers;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.StyleManager;
import com.compat.meparallel.MeParallelCompat;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 两台 MI 样板供应器的界面注册。
 *
 * <p>样式文件放在 {@code assets/ae2/screens/} 下（AE2 的 StyleManager 固定从这个命名空间取）：
 * <ul>
 *   <li>{@code simple_mi_provider_menu.json} —— 初级 5 槽面板样式（背景贴图来自 ae2cs）；</li>
 *   <li>{@code pigmee_mi_provider_menu.json} —— 猪咪 3 槽面板样式（背景贴图来自 pigmeecraft）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = MeParallelCompat.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ProviderScreens {

    private ProviderScreens() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        MenuScreens.ScreenConstructor<SimpleMIProviderMenu, PatternProviderScreen<SimpleMIProviderMenu>> simple =
                (menu, inventory, title) -> new PatternProviderScreen<>(menu, inventory, title,
                        StyleManager.loadStyleDoc("/screens/simple_mi_provider_menu.json"));
        event.register(ProviderMenus.SIMPLE_MENU.get(), simple);

        MenuScreens.ScreenConstructor<PigmeeMIProviderMenu, PigmeeMIProviderScreen> pigmee =
                (menu, inventory, title) -> new PigmeeMIProviderScreen(menu, inventory, title,
                        StyleManager.loadStyleDoc("/screens/pigmee_mi_provider_menu.json"));
        event.register(ProviderMenus.PIGMEE_MENU.get(), pigmee);
    }
}
