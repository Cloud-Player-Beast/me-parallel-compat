package com.compat.meparallel.mixin;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import icu.kudikan.mi_oversize_hatch.machines.components.StackUpgradeComponent;
import icu.kudikan.mi_oversize_hatch.machines.guicomponents.StackUpgradeSlotPanel;
import icu.kudikan.mi_oversize_hatch.util.IItemStackMultiplierAccessor;
import icu.kudikan.mi_oversize_hatch.util.IStackSizeMultiplierUpgradable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 可选混入（0.21.0 从 {@link BridgeHatchEntityMixin} 拆出）：给 ME 桥接仓（含 EV / 超导压变体）
 * 增加 {@code mi_oversize_hatch} 的物品堆叠升级能力。
 *
 * <p>仅当 {@code mi_oversize_hatch} 确实在场时由 {@code OptionalMixinPlugin.shouldApplyMixin}
 * 允许应用；该模组缺席时本类不会被 Mixin 加载/织入，因此本类对
 * {@code icu.kudikan.mi_oversize_hatch.*} 的 implements/调用不会进入核心类的链接路径。
 *
 * <p>应用时行为与原 0.20.0 {@code BridgeHatchEntityMixin} 的堆叠升级部分一致：
 * 注册 {@link StackUpgradeComponent} 与 {@link StackUpgradeSlotPanel}，并实现
 * {@link IStackSizeMultiplierUpgradable}：升级件变化时把 MI 物品槽的单格上限从 64 提到
 * {@code 64 × (1 + 升级件倍率)}。倍率随每个 ConfigurableItemStack 的 NBT 保存，重进世界不用重算。
 */
@Mixin(value = BridgeHatchEntity.class, remap = false)
public abstract class BridgeHatchStackUpgradeMixin extends MachineBlockEntity implements IStackSizeMultiplierUpgradable {

    @Shadow
    @Final
    private MIInventory inventory;

    @Unique
    private StackUpgradeComponent meparallel$stackUpgrades;

    public BridgeHatchStackUpgradeMixin(BEP bep, MachineGuiParameters guiParams, OrientationComponent.Params params) {
        super(bep, guiParams, params);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void meparallel$addStackUpgrades(CallbackInfo ci) {
        StackUpgradeComponent upgrades = new StackUpgradeComponent();
        this.meparallel$stackUpgrades = upgrades;
        this.registerComponents(upgrades);
        this.registerGuiComponent(new StackUpgradeSlotPanel(this).withUpgrades(upgrades));
        this.oversize$upgradeStackSize();
    }

    @Override
    public void oversize$upgradeStackSize() {
        if (this.meparallel$stackUpgrades == null) {
            return;
        }
        int multiplier = Math.max(1, this.meparallel$stackUpgrades.getAddStackMultiplier() + 1);
        for (ConfigurableItemStack stack : this.inventory.getItemStacks()) {
            ((IItemStackMultiplierAccessor) stack).oversize$SetMultiplier(multiplier);
        }
    }
}
