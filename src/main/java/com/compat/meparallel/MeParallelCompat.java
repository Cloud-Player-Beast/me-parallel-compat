package com.compat.meparallel;

import com.compat.meparallel.hatch.HatchVariants;
import com.compat.meparallel.mirror.MirrorProviders;
import com.compat.meparallel.providers.MIProviderVariants;
import com.compat.meparallel.providers.ProviderMenus;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

@Mod(MeParallelCompat.MODID)
public class MeParallelCompat {
    // ⚠ modId 必须匹配 ^[a-z][a-z0-9_]{1,63}$ —— 连字符非法，FML 会拒绝整个 jar。
    public static final String MODID = "me_parallel_compat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MeParallelCompat(IEventBus modEventBus) {
        // mod bus（IEventBus）：模组生命周期事件与 DeferredRegister 的注册挂载点。
        // game bus（NeoForge.EVENT_BUS）：游戏运行期事件；@SubscribeEvent 方法所在对象需先注册。
        NeoForge.EVENT_BUS.register(this);
        LOGGER.info("{} 已加载：为 miparallelhatch 补上 modern-energistics 需要的批量完成通知", MODID);

        // 镜像 MI 样板供应器依赖 modern-energistics 与 AE2；任一缺席就整体跳过，
        // 只保留上面的并行补丁，模组照常可用。
        if (ModList.get().isLoaded("modernenergistics") && ModList.get().isLoaded("ae2")) {
            MirrorProviders.bootstrap(modEventBus);
            ProviderMenus.bootstrap(modEventBus);
            MIProviderVariants.bootstrap(modEventBus);
            HatchVariants.bootstrap(modEventBus);
        } else {
            LOGGER.warn("[{}] 未检测到 modernenergistics / ae2，跳过镜像 MI 样板供应器的注册", MODID);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("{} server starting", MODID);
    }
}
