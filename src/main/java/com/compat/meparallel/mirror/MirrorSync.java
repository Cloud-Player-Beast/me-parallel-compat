package com.compat.meparallel.mirror;

import appeng.api.config.Setting;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.util.IConfigManager;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import com.compat.meparallel.MeParallelCompat;
import com.compat.meparallel.compat.OptionalMods;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 镜像同步逻辑本体：只管“上游是谁 + 配置跟着上游变”。
 *
 * <h2>样板为什么不在同步里</h2>
 * 样板是**虚拟**的：镜像件的逻辑仓固定 0 槽，样板由 {@link MirrorLogic} 经
 * {@link MirrorPatternCache} 在 {@code updatePatterns()/getAvailablePatterns()/pushPattern()} 时
 * 直接向 {@link #upstream()} 现取。
 * 这样面板没有样板槽、拆机没有样板可掉、玩家手里永远拿不到样板物品 —— 早先“复制样板副本”的做法
 * 会被玩家从面板里取出来（处理样板白送一份，还会退化成空白样板），已被彻底移除。
 *
 * <p>这里仍然周期同步配置项（阻断模式 / 终端可见性 / 配方锁…），因为这些不是“按需读取”的。
 */
public final class MirrorSync {

    private static final String NBT_MASTER = "mirrorMiMaster";
    private static final int SYNC_INTERVAL_TICKS = 10;

    private final MirrorTarget target;

    @Nullable
    private MasterLocation master;
    private long nextSyncTick;
    private boolean missingMasterLogged;

    public MirrorSync(MirrorTarget target) {
        this.target = target;
    }

    // ------------------------------------------------------------------ 绑定

    public boolean hasMaster() {
        return master != null;
    }

    @Nullable
    public MasterLocation getMasterLocation() {
        return master;
    }

    /**
     * 解析上游（未绑定时为 null）。样板逻辑每次刷新样板都调它。
     */
    @Nullable
    public MirrorTarget upstream() {
        if (master == null) {
            return null;
        }
        if (!(target.blockEntity().getLevel() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return resolveMaster(serverLevel);
    }

    /**
     * @return 是否立刻解析到上游；{@code false} 表示上游区块未加载（绑定仍生效，之后自动补同步）
     */
    public boolean bind(MasterLocation location) {
        BlockEntity blockEntity = target.blockEntity();
        if (!(blockEntity.getLevel() instanceof ServerLevel serverLevel)) {
            return false;
        }

        MasterLocation self = new MasterLocation(serverLevel.dimension(), blockEntity.getBlockPos(), null);
        if (location.sameBlock(self)) {
            return false;
        }

        master = location;
        nextSyncTick = 0;
        missingMasterLogged = false;
        MirrorTarget upstream = resolveMaster(serverLevel);
        if (upstream != null) {
            syncSettings(upstream);
        }
        target.refreshPatterns();
        target.persist();
        return upstream != null;
    }

    public void unbind() {
        master = null;
        missingMasterLogged = false;
        target.refreshPatterns();
        target.persist();
    }

    // ------------------------------------------------------------------ 周期

    public void tick() {
        if (!(target.blockEntity().getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (serverLevel.getGameTime() < nextSyncTick) {
            return;
        }
        nextSyncTick = serverLevel.getGameTime() + SYNC_INTERVAL_TICKS;

        MirrorTarget upstream = resolveMaster(serverLevel);
        if (upstream == null) {
            if (master != null) {
                if (!missingMasterLogged) {
                    missingMasterLogged = true;
                    MeParallelCompat.LOGGER.debug("[me_parallel_compat] 镜像供应器 {} 的上游 {} 暂不可用，等待重试",
                            target.blockEntity().getBlockPos(), master.pos());
                }
                // 上游拆了/区块卸了：样板快照要清空，否则会继续用旧样板下单。
                target.refreshPatterns();
            }
            return;
        }
        missingMasterLogged = false;
        syncSettings(upstream);
        // 样板虚拟化：上游改样板不会通知我们，只能自己周期性重算；
        // 只有样板集合真的变了，refreshPatterns() 才会给 AE2 发 requestUpdate。
        target.refreshPatterns();
    }

    // ------------------------------------------------------------- 持久化

    public void save(CompoundTag tag) {
        if (master != null) {
            tag.put(NBT_MASTER, master.toTag());
        } else {
            tag.remove(NBT_MASTER);
        }
    }

    public void load(CompoundTag tag) {
        master = tag.contains(NBT_MASTER, Tag.TAG_COMPOUND) ? MasterLocation.fromTag(tag.getCompound(NBT_MASTER)) : null;
        nextSyncTick = 0;
        missingMasterLogged = false;
    }

    // -------------------------------------------------------------- 同步实现

    private void syncSettings(MirrorTarget upstream) {
        // 优先级不抄：{@link MirrorLogic#getPriority()} 直接读上游，AE2CS 也是这么做的。
        // 这里只同步“会影响镜像件自己推料判定”的配置项（阻断模式 / 配方锁 …）。
        if (syncConfig(upstream)) {
            target.persist();
        }
    }

    private boolean syncConfig(MirrorTarget upstream) {
        IConfigManager mine = target.config();
        IConfigManager theirs = upstream.config();
        boolean changed = false;
        for (Setting<?> setting : theirs.getSettings()) {
            if (!mine.hasSetting(setting)) {
                continue;
            }
            changed |= copySetting(mine, theirs, setting);
        }
        return changed;
    }

    /**
     * AE2 的 {@code Setting<T extends Enum<T>>} 没法用通配符安全转发，按 AE2 自己的习惯走裸类型：
     * 擦除后 {@code getSetting}/{@code putSetting} 的实际入参都是 {@code Enum}。
     */
    @SuppressWarnings("rawtypes")
    private static boolean copySetting(IConfigManager targetManager, IConfigManager sourceManager, Setting setting) {
        if (Objects.equals(targetManager.getSetting(setting), sourceManager.getSetting(setting))) {
            return false;
        }
        targetManager.putSetting(setting, sourceManager.getSetting(setting));
        return true;
    }

    // -------------------------------------------------------------- 上游解析

    @Nullable
    private MirrorTarget resolveMaster(ServerLevel level) {
        MasterLocation location = master;
        if (location == null) {
            return null;
        }

        ServerLevel masterLevel = location.dimension().equals(level.dimension())
                ? level
                : level.getServer().getLevel(location.dimension());
        if (masterLevel == null || !masterLevel.hasChunkAt(location.pos())) {
            return null;
        }

        BlockEntity blockEntity = masterLevel.getBlockEntity(location.pos());
        if (blockEntity == null || blockEntity.isRemoved()) {
            return null;
        }

        Object candidate = location.side() == null ? blockEntity : partAt(blockEntity, location.side());
        return asMirrorTarget(candidate);
    }

    @Nullable
    private static IPart partAt(BlockEntity blockEntity, Direction side) {
        return blockEntity instanceof IPartHost partHost ? partHost.getPart(side) : null;
    }

    /**
     * 把“可能是上游”的对象转成 {@link MirrorTarget}；镜像件本身不允许当上游（拒绝链式镜像）。
     *
     * <p>AE2 系宿主走恒载路径；AdvancedAE 是可选联动，只有 {@code advanced_ae} 已加载时才调用
     * {@link AdvancedAeCompat}（保证缺席时不会加载链接 AdvancedAE 类型的辅助类）。
     */
    @Nullable
    private static MirrorTarget asMirrorTarget(@Nullable Object candidate) {
        if (candidate == null || candidate instanceof MirrorProvider) {
            return null;
        }
        if (candidate instanceof PatternProviderLogicHost ae2Host) {
            return MirrorTarget.of(ae2Host);
        }
        if (OptionalMods.isLoaded(OptionalMods.ADVANCED_AE)) {
            MirrorTarget advanced = AdvancedAeCompat.wrapIfAdvanced(candidate);
            if (advanced != null) {
                return advanced;
            }
        }
        return null;
    }
}
