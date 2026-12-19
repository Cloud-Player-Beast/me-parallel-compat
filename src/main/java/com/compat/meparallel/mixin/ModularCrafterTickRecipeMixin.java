package com.compat.meparallel.mixin;

import aztech.modern_industrialization.MIAdvancementTriggers;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessCondition;
import aztech.modern_industrialization.util.Simulation;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.ModularCrafterAccessBehavior;
import net.swedz.tesseract.neoforge.compat.mi.hook.MIHookEfficiency;
import net.swedz.tesseract.neoforge.compat.mi.hook.MIHooks;
import net.swedz.tesseract.neoforge.compat.mi.hook.context.machine.EfficiencyMIHookContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 把 {@code clearLocks()} 的调用点补回 {@code tickRecipe()}，让
 * modern-energistics 的 {@code ModularCrafterMixin} 能重新注入。
 *
 * <h2>问题</h2>
 * tesseract-api <b>1.12.23</b> 把「配方完成时清输出仓机器锁」的时机改了：
 * <ul>
 *   <li>1.12.21：{@code tickRecipe()} 里配方做完那段直接 {@code putOutputs(...)} →
 *       {@code clearLocks()} → {@code usedEnergy = 0}；</li>
 *   <li>1.12.23：新增 {@code finishedRecipe} 字段，{@code clearLocks()} 被挪进
 *       {@code resetFinishedState()}，而 {@code resetFinishedState()} 在 tick 开头调用。</li>
 * </ul>
 * modern-energistics 1.0.0 的 {@code ModularCrafterMixin#miae$complete} 仍按
 * {@code @At(value = INVOKE, target = AbstractModularCrafterComponent.clearLocks()V)}
 * 注入 {@code tickRecipe()}，而它的 mixin 配置写了 {@code injectors.defaultRequire = 1}
 * → 注入点消失 = 硬失败 = <b>整个模组加载崩溃</b>
 * （{@code InjectionError: ... miae$complete ... (0/1) succeeded. Scanned 0 target(s).}）。
 *
 * <h2>本补丁</h2>
 * 用 {@code @Overwrite} 把 {@code tickRecipe()} 换成本类里的实现——内容与 1.12.23 反编译源码
 * <b>一致</b>，只做一处等价内联：把 {@code resetFinishedState()} 的调用原地展开成
 * {@code if (finishedRecipe) { finishedRecipe = false; clearLocks(); }}。
 * 于是 {@code tickRecipe()} 的字节码里重新出现
 * {@code INVOKEVIRTUAL AbstractModularCrafterComponent.clearLocks()V}，
 * modern-energistics 的注入点回来了，官方 jar 一行不用改。
 *
 * <p>Mixin 的注入点扫描发生在所有 mixin 合并之后（{@code ApplicatorPass.INJECT_PREPARE}），
 * 所以本 {@code @Overwrite} 与 modern-energistics 那个 mixin 谁先应用都不影响结果。
 *
 * <p>行为差异只有一处：{@code miae$complete} 现在在「做完的下一个 tick 开头」触发，
 * 而不是「做完那一 tick 内」——批处理账本晚 1 tick 结账，可忽略。
 *
 * <p>⚠ priority 必须是 <b>低于 1000</b> 的值：Mixin 的规则是「注入方 mixin 的 priority
 * 必须 <b>大于</b> 被 @Overwrite 的那个 mixin 的 priority」
 * （{@code InjectionPoint.checkPriority} = {@code targetPriority < mixinPriority}）。
 * 填默认 1000 时 modern-energistics / mi-tweaks（也是 1000）会被判定成
 * “cannot inject into tickRecipe merged by ... with priority 1000” 直接崩。
 * 取 100 是为了给所有常见 priority（500/1000/1500）留出注入空间。
 *
 * <p>⚠ <b>方法体里的每个调用/字段引用的 owner 都必须与原文一致</b>：
 * tickRecipe 里有两处 {@code getRecipeEuCost} / {@code doConditionsMatchForRecipe}
 * （声明在 {@code ActiveRecipeHolder} 接口、由子类实现）。原文是
 * {@code invokevirtual AbstractModularCrafterComponent.xxx}；
 * 若写成 {@code ((ModularCrafterAccess<R>) this).xxx(...)} 就会变成
 * {@code invokeinterface}，miei（Extended Industrialization）的
 * {@code @WrapOperation(target = ...AbstractModularCrafterComponent;doConditionsMatchForRecipe...)}
 * 就匹配不到，又是 {@code (0/1) succeeded} 崩。
 * 所以这里一律强转成 {@code AbstractModularCrafterComponent<R>} 再调用，
 * 让 javac 继续发 {@code invokevirtual}。
 *
 * <p>⚠ <b>升级 tesseract-api 后必须重新对比</b>：反编译
 * {@code net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent}
 * 的 {@code tickRecipe()}，逐行核对本文件；上游若自己把 {@code clearLocks()} 移回
 * {@code tickRecipe()}，直接删掉本 mixin（连同 mixin 配置里的条目）。
 */
@Mixin(value = AbstractModularCrafterComponent.class, remap = false, priority = 100)
public abstract class ModularCrafterTickRecipeMixin<R> {

    @Shadow
    protected R activeRecipe;

    @Shadow
    protected boolean matchesMultipleRecipes;

    @Shadow
    protected boolean finishedRecipe;

    @Shadow
    protected long usedEnergy;

    @Shadow
    protected long recipeEnergy;

    @Shadow
    protected long recipeMaxEu;

    @Shadow
    protected int efficiencyTicks;

    @Shadow
    protected int maxEfficiencyTicks;

    @Shadow
    protected long previousBaseEu;

    @Shadow
    protected long previousMaxEu;

    @Shadow
    protected int lastForcedTick;

    @Shadow
    protected ModularCrafterAccessBehavior behavior;

    @Shadow
    protected MachineProcessCondition.Context conditionContext;

    @Shadow
    public abstract boolean hasActiveRecipe();

    @Shadow
    protected abstract void clearLocks();

    @Shadow
    protected abstract void onTick();

    @Shadow
    protected abstract void loadDelayedActiveRecipe();

    @Shadow
    protected abstract boolean updateActiveRecipe();

    @Shadow
    protected abstract boolean putOutputs(R recipe, boolean simulate, boolean ignoreLocked);

    @Shadow
    protected abstract long getRecipeMaxEu(long baseEu, long totalEu, int efficiency);

    @Shadow
    protected abstract int getRecipeMaxEfficiencyTicks(R recipe);

    @Shadow
    protected abstract void clearActiveRecipeIfPossible();

    /**
     * tesseract 1.12.23 {@code tickRecipe()} 的等价副本，仅把 {@code resetFinishedState()}
     * 原地展开，使 {@code clearLocks()} 调用重新出现在本方法里。
     *
     * @author me_parallel_compat
     * @reason modern-energistics 的 mixin 依赖 tickRecipe 里的 clearLocks 调用点
     */
    @Overwrite
    public boolean tickRecipe() {
        if (this.behavior.getCrafterWorld().isClientSide()) {
            throw new IllegalStateException("May not call client side.");
        }
        EfficiencyMIHookContext context = new EfficiencyMIHookContext(
                this.conditionContext.getBlockEntity(),
                this.hasActiveRecipe(),
                this.maxEfficiencyTicks,
                this.efficiencyTicks,
                this.recipeMaxEu
        );
        MIHooks.triggerHookEfficiencyListeners(context, MIHookEfficiency::onTickStart);
        this.efficiencyTicks = context.getEfficiencyTicks();

        // === 原 resetFinishedState() 的内容，原地展开（唯一一处 clearLocks 调用点） ===
        if (this.finishedRecipe) {
            this.finishedRecipe = false;
            this.clearLocks();
        }

        this.onTick();
        boolean active = false;
        boolean enabled = this.behavior.isEnabled();
        this.loadDelayedActiveRecipe();
        boolean started = false;
        if (this.usedEnergy == 0L && enabled && this.behavior.canConsumeEu(1L)) {
            boolean matchesMultipleRecipesBefore = this.matchesMultipleRecipes;
            started = this.updateActiveRecipe();
            if (this.matchesMultipleRecipes && !matchesMultipleRecipesBefore) {
                this.behavior.getStatsOrDummy().triggerAdvancement(
                        this.behavior.getCrafterWorld(),
                        MIAdvancementTriggers.OVERLAPPING_RECIPES
                );
            }
        }

        if (this.activeRecipe != null) {
            this.lastForcedTick = 0;
        }

        long eu = 0L;
        if (this.activeRecipe != null) {
            if ((this.usedEnergy > 0L || started) && enabled) {
                this.recipeMaxEu = this.getRecipeMaxEu(
                        ((AbstractModularCrafterComponent<R>) (Object) this).getRecipeEuCost(this.activeRecipe),
                        this.recipeEnergy,
                        this.efficiencyTicks
                );
                eu = ((AbstractModularCrafterComponent<R>) (Object) this).doConditionsMatchForRecipe(this.activeRecipe)
                        ? this.behavior.consumeEu(Math.min(this.recipeMaxEu, this.recipeEnergy - this.usedEnergy), Simulation.ACT)
                        : 0L;
                active = eu > 0L;
                this.usedEnergy += eu;
                if (this.usedEnergy == this.recipeEnergy) {
                    this.putOutputs(this.activeRecipe, false, false);
                    this.usedEnergy = 0L;
                    this.finishedRecipe = true;
                }
            } else if (this.behavior.isOverdriving()) {
                eu = ((AbstractModularCrafterComponent<R>) (Object) this).doConditionsMatchForRecipe(this.activeRecipe)
                        ? this.behavior.consumeEu(this.recipeMaxEu, Simulation.ACT)
                        : 0L;
                active = eu > 0L;
            }
        }

        if (this.activeRecipe != null
                && (this.previousBaseEu != this.behavior.getBaseRecipeEu()
                || this.previousMaxEu != this.behavior.getMaxRecipeEu() + this.behavior.getMaxRecipeEuBonus())) {
            this.previousBaseEu = this.behavior.getBaseRecipeEu();
            this.previousMaxEu = this.behavior.getMaxRecipeEu() + this.behavior.getMaxRecipeEuBonus();
            this.maxEfficiencyTicks = this.getRecipeMaxEfficiencyTicks(this.activeRecipe);
            this.efficiencyTicks = Math.min(this.efficiencyTicks, this.maxEfficiencyTicks);
        }

        if (this.finishedRecipe) {
            if (this.efficiencyTicks < this.maxEfficiencyTicks) {
                this.efficiencyTicks++;
            }
        } else if (eu < this.recipeMaxEu && this.efficiencyTicks > 0) {
            this.efficiencyTicks--;
        }

        long euUsed = eu;
        EfficiencyMIHookContext endContext = new EfficiencyMIHookContext(
                this.conditionContext.getBlockEntity(),
                this.hasActiveRecipe(),
                this.maxEfficiencyTicks,
                this.efficiencyTicks,
                this.recipeMaxEu
        );
        MIHooks.triggerHookEfficiencyListeners(endContext, (h, c) -> h.onTickEnd(c, euUsed));
        this.efficiencyTicks = endContext.getEfficiencyTicks();
        if (!this.finishedRecipe) {
            this.clearActiveRecipeIfPossible();
        }

        return active;
    }
}
