package com.compat.meparallel.providers;

import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.implementations.MenuTypeBuilder;
import com.compat.meparallel.MeParallelCompat;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 两台 MI 样板供应器的菜单类型。
 *
 * <p>初级（simple）：直接复用 AE2 {@code PatternProviderMenu}（外观背景贴图来自 ae2cs）。
 * 猪咪（pigmee）：自建 {@link PigmeeMIProviderMenu}（3 槽布局，外观背景贴图来自 pigmeecraft）。
 */
public final class ProviderMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MeParallelCompat.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<SimpleMIProviderMenu>> SIMPLE_MENU =
            MENUS.register("simple_mi_provider_menu", () -> {
                MenuType<SimpleMIProviderMenu> type = MenuTypeBuilder
                        .create(SimpleMIProviderMenu::new, PatternProviderLogicHost.class)
                        .withMenuTitle(host -> Component.translatable(
                                "block.modernenergistics.simple_mi_pattern_provider"))
                        .buildUnregistered(id("simple_mi_provider_menu"));
                SimpleMIProviderMenu.TYPE = type;
                return type;
            });

    public static final DeferredHolder<MenuType<?>, MenuType<PigmeeMIProviderMenu>> PIGMEE_MENU =
            MENUS.register("pigmee_mi_provider_menu", () -> {
                MenuType<PigmeeMIProviderMenu> type = MenuTypeBuilder
                        .create(PigmeeMIProviderMenu::new, PigmeeMIProviderEntity.class)
                        .withMenuTitle(host -> Component.translatable(
                                "block.modernenergistics.pigmee_mi_pattern_provider"))
                        .buildUnregistered(id("pigmee_mi_provider_menu"));
                PigmeeMIProviderMenu.TYPE = type;
                return type;
            });

    private ProviderMenus() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        MENUS.register(modEventBus);
        MeParallelCompat.LOGGER.info("[me_parallel_compat] MI 样板供应器菜单已注册（初级 5 槽 / 猪咪 3 槽）");
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MeParallelCompat.MODID, path);
    }
}
