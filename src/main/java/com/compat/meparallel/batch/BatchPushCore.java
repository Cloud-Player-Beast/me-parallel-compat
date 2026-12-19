package com.compat.meparallel.batch;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import com.mojang.logging.LogUtils;
import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import dev.mehdi.modernenergistics.block.SingleMachineProvider;
import dev.mehdi.modernenergistics.core.BatchDispatch;
import dev.mehdi.modernenergistics.core.MachineBridge;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;

/**
 * Modern Energistics MI 样板供应器的批量推送核心逻辑（Thunderbolt {@code IBatchCraftingProvider}
 * 约定的容量查询与推送算法本体）。
 *
 * <p>0.21.0 把原先写在 {@code PatternProviderLogicBatchMixin} 里的算法原样搬到此恒载辅助类：
 * 本类只依赖必需前置（ME / AE2 / MI / Minecraft），不引用 Thunderbolt 或任何可选模组的类型。
 * {@code thunderbolt} 在场时，可选的 {@code PatternProviderLogicBatchMixin} 仅负责实现
 * {@code IBatchCraftingProvider} 并把两个方法委托到这里；{@code thunderbolt} 缺席时本类不会被
 * 任何核心路径加载/调用，也不会向 AE2 类织入任何接口。
 *
 * <h2>接口约定（0.16.0 修正，随原实现保留）</h2>
 * Thunderbolt 的 {@code pushBatch} 返回的是 <b>没塞进去的份数</b>，不是塞进去的份数：
 * {@code BatchExecutor} 里是 {@code dispatched = slice - leftover}，
 * 默认实现也是 {@code pushPattern(...) == 0}。0.15.x 返回「成功份数」，
 * 于是推送成功时被当成「一份都没进」（dispatched=0，材料被注回 CPU），
 * 随后真正失败时又返回 0 被当成「全进去了」（CPU 扣账但机器里没有料）——
 * 这就是「送出去一批之后就不动了」的根因。
 *
 * <h2>容量</h2>
 * {@code getBatchCapacity} 报告 {@link Long#MAX_VALUE}，真实可接受份数由 {@code pushBatch}
 * 用 {@link SingleMachineProvider#fits}（纯模拟，不塞物品）二分求出；
 * 机器忙 / 输出没清空时报告 0，AE2LT 就不会白抽材料。
 *
 * <p>关键点：modern-energistics 的 MachineBridge 用 {@link BatchDispatch} 的 ThreadLocal
 * 上下文决定「这一批算几份」（锁剩余量、产物放大）。模拟与推送都必须包在
 * {@code BatchDispatch.run(pattern, copies, ...)} 里。</p>
 */
public final class BatchPushCore {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * 单次请求的硬上限 = 一次可以塞进去的最大份数上限。
     *
     * <p>{@code BatchDispatch.run} 的份数是 {@code int}，所以一次最多 {@code Integer.MAX_VALUE} 份；
     * 真实能塞多少完全由机器输入仓容量决定（{@code SingleMachineProvider.fits} 模拟），
     * 这里不再留 65536 之类的经验值。</p>
     */
    private static final long MAX_BATCH = (long) Integer.MAX_VALUE;

    private static final AtomicLong SUCCESS_LOGS = new AtomicLong();
    private static final AtomicLong FAIL_LOGS = new AtomicLong();
    private static final Map<Object, String> LAST_STATUS = new WeakHashMap<>();
    private static final AtomicLong STATUS_LOGS = new AtomicLong();

    private BatchPushCore() {
    }

    private static boolean isMiProvider(PatternProviderLogicHost host) {
        return host instanceof BlockEntity be
                && "modernenergistics".equals(
                        BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).getNamespace());
    }

    /** 对应 Thunderbolt {@code getBatchCapacity}：机器空闲且输出清空时返回 {@code Long.MAX_VALUE}，否则 0。 */
    public static long getBatchCapacity(PatternProviderLogicHost host, IPatternDetails pattern) {
        if (!isMiProvider(host) || host == null) {
            return 0L;
        }
        // 机器忙 / 输出没被抽走时不要报容量：否则 AE2LT 会白抽一大批材料再注回去。
        return anyTargetIdle((BlockEntity) host) ? Long.MAX_VALUE : 0L;
    }

    /**
     * 对应 Thunderbolt {@code pushBatch}：返回「没塞进去的份数」。
     *
     * @param host 样板供应器宿主（被织入的 PatternProviderLogic 的 host 字段）
     * @param self 被织入的 PatternProviderLogic 实例（作为 ICraftingProvider 推送）
     */
    public static long pushBatch(PatternProviderLogicHost host, ICraftingProvider self,
                                 IPatternDetails pattern, KeyCounter[] table, long copies) {
        if (!isMiProvider(host) || host == null || copies <= 0L) {
            return Math.max(0L, copies);
        }
        BlockEntity be = (BlockEntity) host;
        long cap = Math.min(copies, MAX_BATCH);

        long accepted = maxAccepted(be, pattern, table, cap);

        if (accepted > 0L) {
            long count = accepted;
            boolean ok;
            try {
                ok = BatchDispatch.run(pattern, (int) count,
                        () -> self.pushPattern(pattern, scale(pattern, table, count)));
            } catch (RuntimeException e) {
                ok = false;
            }
            // push 是全有或全无（MachineBridge.accepts 用 Transaction 提交）：失败即一份没进。
            if (!ok) {
                accepted = 0L;
            }
        }

        if (accepted > 0L && SUCCESS_LOGS.incrementAndGet() <= 200) {
            LOGGER.info("[mpc] batch push: req={} accepted={} (pattern {}, host {})",
                    copies, accepted, pattern, host.getClass().getName());
            String status = bridgeStatus(be);
            if (!status.equals(LAST_STATUS.get(host)) && STATUS_LOGS.incrementAndGet() <= 200) {
                LAST_STATUS.put(host, status);
                LOGGER.info("[mpc] bridge status: {}", status);
            }
        } else if (accepted <= 0L && FAIL_LOGS.incrementAndGet() <= 40) {
            LOGGER.info("[mpc] batch push rejected: req={} (pattern {}, host {}): {}",
                    copies, pattern, host.getClass().getName(), bridgeStatus(be));
        }

        // Thunderbolt 约定：返回「没塞进去的份数」。
        return copies - accepted;
    }

    /**
     * 求这台机器单次最多能收下多少份。
     *
     * <p>先试整单；塞不下就指数翻倍探测（1、2、4…）找到第一个失败点，
     * 再在 [最后一个成功, 第一个失败) 里二分。份数上限由 {@link #MAX_BATCH} 决定，
     * 不再有「一次只推 64/65536」这种写死值。</p>
     */
    private static long maxAccepted(BlockEntity be, IPatternDetails pattern, KeyCounter[] table, long cap) {
        if (cap <= 0L) {
            return 0L;
        }
        if (fits(be, pattern, table, cap)) {
            return cap;
        }
        long good = 0L;
        long probe = 1L;
        while (probe < cap) {
            if (!fits(be, pattern, table, probe)) {
                break;
            }
            good = probe;
            probe = Math.min(cap, probe * 2L);
        }
        if (good <= 0L) {
            return 0L;
        }
        long lo = good + 1L;
        long hi = Math.min(probe, cap) - 1L;
        long best = good;
        while (lo <= hi) {
            long mid = lo + (hi - lo) / 2L;
            if (fits(be, pattern, table, mid)) {
                best = mid;
                lo = mid + 1L;
            } else {
                hi = mid - 1L;
            }
        }
        return best;
    }

    private static boolean fits(BlockEntity provider, IPatternDetails pattern, KeyCounter[] table, long count) {
        try {
            return BatchDispatch.run(pattern, (int) count,
                    () -> SingleMachineProvider.fits(provider, pattern, scale(pattern, table, count)));
        } catch (ArithmeticException | IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean anyTargetIdle(BlockEntity provider) {
        if (!(provider instanceof SingleMachineProvider smp)) {
            return false;
        }
        var level = provider.getLevel();
        if (level == null) {
            return false;
        }
        for (Direction dir : smp.getTargets()) {
            BlockEntity target = level.getBlockEntity(provider.getBlockPos().relative(dir));
            if (target == null) {
                continue;
            }
            MachineBridge bridge = target instanceof BridgeHatchEntity hatch ? hatch.bridge() : MachineBridge.find(target);
            if (bridge != null && !bridge.running() && !bridge.lock.busy() && bridge.outputsEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static String bridgeStatus(BlockEntity provider) {
        try {
            if (!(provider instanceof SingleMachineProvider smp)) {
                return "not single-machine provider";
            }
            StringBuilder sb = new StringBuilder();
            var level = provider.getLevel();
            if (level == null) {
                return "no level";
            }
            for (Direction dir : smp.getTargets()) {
                BlockEntity target = level.getBlockEntity(provider.getBlockPos().relative(dir));
                if (target == null) {
                    sb.append(dir).append(":empty; ");
                    continue;
                }
                MachineBridge bridge = target instanceof BridgeHatchEntity hatch
                        ? hatch.bridge()
                        : MachineBridge.find(target);
                if (bridge == null) {
                    sb.append(dir).append(":no-bridge(").append(target.getClass().getSimpleName()).append("); ");
                    continue;
                }
                sb.append(dir).append(":status=").append(bridge.status)
                        .append(" running=").append(bridge.running())
                        .append(" lockBusy=").append(bridge.lock.busy())
                        .append(" remaining=").append(bridge.lock.remaining())
                        .append(" outputsEmpty=").append(bridge.outputsEmpty())
                        .append(" recipe=").append(bridge.lock.recipe()).append("; ");
            }
            return sb.toString();
        } catch (Throwable t) {
            return "status? " + t;
        }
    }

    private static KeyCounter[] scale(IPatternDetails pattern, KeyCounter[] table, long copies) {
        int size = table != null ? table.length : (pattern != null ? pattern.getInputs().length : 0);
        KeyCounter[] scaled = new KeyCounter[size];
        for (int i = 0; i < size; i++) {
            KeyCounter dst = new KeyCounter();
            KeyCounter src = table != null && i < table.length ? table[i] : null;
            if (src != null) {
                for (var entry : src) {
                    long amount = Math.multiplyExact(entry.getLongValue(), copies);
                    if (amount > 0L) {
                        dst.add(entry.getKey(), amount);
                    }
                }
            }
            scaled[i] = dst;
        }
        return scaled;
    }
}
