package com.compat.meparallel.mixin;

import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.CrafterComponent;
import com.compat.meparallel.MeParallelCompat;
import dev.mehdi.modernenergistics.core.MachineBridge;
import icu.kudikan.miparallelhatch.api.machine.IParallelCrafterComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 miparallelhatch 与 modern-energistics 的批量完成信号冲突。
 *
 * <h2>两边的模型</h2>
 * <ul>
 *   <li>modern-energistics：{@code BatchDispatch.run(pattern, count, supplier)} 把整单
 *       {@code count} 份输入一次性推给机器，然后 {@code BatchLock.accept(recipe, remaining = count)}
 *       上锁，期望机器做满 count 份后 remaining 归零、解锁、允许下一次下单。
 *       锁 busy 期间<b>不再推送任何材料</b>。</li>
 *   <li>miparallelhatch：一批消耗 N 份料、产出 N 份产物，但只触发一次「配方完成」回调，
 *       所以 modern-energistics 的 remaining 每批只减 1 而不是 N。</li>
 * </ul>
 *
 * <h2>两种失灵</h2>
 * <ol>
 *   <li><b>账本欠账</b>：每批少减 N−1，料做完了 remaining 还有余额 → 锁不解 → 供应器不投料
 *       → 机器断料停摆。用户最初报的「只能下一次单」。</li>
 *   <li><b>输入仓容量不足</b>：ME 一次要推整单（可能几百上千份），机器输入仓塞不下，
 *       只进得去一部分；机器做完手上那部分就断料，而 remaining 还差很多 → 同样死锁。</li>
 * </ol>
 *
 * <h2>本补丁</h2>
 * ① 每批完成补发 N−1 次 {@code completed()}，把账本按真实份数递减（治模式 1）。
 * ② 连续 40 tick 无活跃配方而锁仍 busy，判定断料，结账到 0 让 ME 重新推料（治模式 2）。
 *
 * <p>不做「无条件结账到 0」：那会让 ME 在整单没做完时以为订单完成，切到下一个 pattern，
 * 出现「合成油做到一半突然进熔融宝石」那种跨配方混料（实测过）。
 *
 * <p>⚠ 本类所在的包 {@code com.compat.meparallel.mixin} 被 Mixin 框架整包接管，
 * <b>不能放任何普通类（含内部类/静态嵌套类）</b>，否则加载时抛
 * {@code IllegalClassLoadError: ... is in a defined mixin package}。
 * 所以这里只用 {@code @Unique} 字段和方法，辅助类一律放在 mixin 包之外。
 * 断料检查也不需要外部 tick 驱动 —— {@code tickRecipe} 本身就每 tick 调用一次。
 */
@Mixin(value = CrafterComponent.class, remap = false)
public class CrafterComponentMixin {

    /** 断料判定阈值（tick）。20 tick = 1 秒；正常出货节奏是每秒一批左右。 */
    @Unique
    private static final int meParallelCompat$STALL_TICKS = 40;

    /** 该 CrafterComponent 所属机器。MI 没把 owner 存成字段，在构造时截获。 */
    @Unique
    private MachineBlockEntity meParallelCompat$owner;

    /** 上一 tick 是否有活跃配方。 */
    @Unique
    private boolean meParallelCompat$wasActive;

    /** 本轮配方运行期间见过的最大并行数。完成那 tick 读到的值已被重置，必须提前记峰值。 */
    @Unique
    private int meParallelCompat$maxParallel;

    /** 连续无活跃配方的 tick 计数。 */
    @Unique
    private int meParallelCompat$idleTicks;

    /** 是否见过并行数 > 1（确认这台机器装了并行仓）。 */
    @Unique
    private boolean meParallelCompat$parallelCapable;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void meParallelCompat$captureOwner(MachineBlockEntity owner,
                                              CrafterComponent.Inventory inventory,
                                              CrafterComponent.Behavior behavior,
                                              CallbackInfo ci) {
        this.meParallelCompat$owner = owner;
    }

    @Inject(method = "tickRecipe", at = @At("RETURN"), remap = false)
    private void meParallelCompat$onTickRecipe(CallbackInfoReturnable<Boolean> cir) {
        if (!(this instanceof IParallelCrafterComponent parallelCrafter)) {
            return;
        }

        int parallel;
        boolean active;
        try {
            parallel = parallelCrafter.miParallelHatch$getActiveParallelRecipes();
            active = ((CrafterComponent) (Object) this).hasActiveRecipe();
        } catch (Throwable t) {
            return;
        }

        if (parallel > 1) {
            meParallelCompat$parallelCapable = true;
        }
        if (!meParallelCompat$parallelCapable) {
            return;
        }

        if (active) {
            meParallelCompat$idleTicks = 0;
            if (parallel > meParallelCompat$maxParallel) {
                meParallelCompat$maxParallel = parallel;
            }
        } else {
            if (meParallelCompat$wasActive) {
                // 一批刚做完：按峰值并行数补发 N−1 次。
                int done = Math.max(meParallelCompat$maxParallel, 1);
                if (done > 1) {
                    meParallelCompat$compensate(done);
                }
                meParallelCompat$maxParallel = 0;
                meParallelCompat$idleTicks = 0;
            } else {
                if (meParallelCompat$idleTicks < Integer.MAX_VALUE) {
                    meParallelCompat$idleTicks++;
                }
                if (meParallelCompat$idleTicks == meParallelCompat$STALL_TICKS) {
                    meParallelCompat$stallCheck();
                }
            }
        }

        meParallelCompat$wasActive = active;
    }

    /**
     * 补发「并行数 − 1」次完成通知。
     * 补少了锁不解（断料），补多了整单账本提前清空（跨配方混料）。
     */
    @Unique
    private void meParallelCompat$compensate(int parallelCount) {
        try {
            MachineBridge bridge = meParallelCompat$bridge();
            if (bridge == null || bridge.lock == null || !bridge.lock.busy()) {
                return;
            }
            long before = bridge.lock.remaining();
            int drained = 0;
            for (int i = 0; i < parallelCount - 1; i++) {
                if (!bridge.lock.busy()) {
                    break;
                }
                long prev = bridge.lock.remaining();
                bridge.completed();
                drained++;
                if (bridge.lock.busy() && bridge.lock.remaining() >= prev) {
                    break;
                }
            }
            MeParallelCompat.LOGGER.info(
                    "[me_parallel_compat] 并行 {} 份完成，补发 {} 次（remaining {} -> {}）@ {}",
                    parallelCount, drained, before, bridge.lock.remaining(),
                    meParallelCompat$owner == null ? null : meParallelCompat$owner.getBlockPos());
        } catch (Throwable t) {
            MeParallelCompat.LOGGER.warn("[me_parallel_compat] 补发完成通知时出错", t);
        }
    }

    /**
     * 断料兜底：机器长时间没有配方但锁仍 busy，把锁结账到 0 让 ME 重新推料。
     */
    @Unique
    private void meParallelCompat$stallCheck() {
        try {
            MachineBridge bridge = meParallelCompat$bridge();
            if (bridge == null || bridge.lock == null || !bridge.lock.busy()) {
                return;
            }
            long before = bridge.lock.remaining();
            int drained = 0;
            while (bridge.lock.busy() && drained < 60000) {
                long prev = bridge.lock.remaining();
                bridge.completed();
                drained++;
                if (bridge.lock.busy() && bridge.lock.remaining() >= prev) {
                    break;
                }
            }
            meParallelCompat$idleTicks = 0;
            MeParallelCompat.LOGGER.warn(
                    "[me_parallel_compat] 检测到断料（{} tick 无配方），结账 remaining {} -> {}（{} 次）@ {}",
                    meParallelCompat$STALL_TICKS, before, bridge.lock.remaining(), drained,
                    meParallelCompat$owner == null ? null : meParallelCompat$owner.getBlockPos());
        } catch (Throwable t) {
            MeParallelCompat.LOGGER.warn("[me_parallel_compat] 断料兜底时出错", t);
        }
    }

    @Unique
    private MachineBridge meParallelCompat$bridge() {
        if (meParallelCompat$owner == null) {
            return null;
        }
        return MachineBridge.find(meParallelCompat$owner);
    }
}
