package com.compat.meparallel.mixin;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import com.compat.meparallel.hatch.HatchVariants;
import dev.mehdi.modernenergistics.ModernEnergistics;
import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import icu.kudikan.mi_oversize_hatch.machines.components.StackUpgradeComponent;
import icu.kudikan.mi_oversize_hatch.machines.guicomponents.StackUpgradeSlotPanel;
import icu.kudikan.mi_oversize_hatch.util.IItemStackMultiplierAccessor;
import icu.kudikan.mi_oversize_hatch.util.IStackSizeMultiplierUpgradable;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 给 modern-energistics 的 {@code me_io_hatch}（含 {@code ev_/superconductor_} 变体）补两件事：
 *
 * <h2>1. 档位化：能量缓存 / 流体槽容量 / 方块实体类型</h2>
 * 原版 {@link BridgeHatchEntity} 的构造里把 600 × HV、1,024,000 mB、ME 自己的方块实体类型写死。
 * 这里在构造过程中按实际子类（{@link HatchVariants}）替换三处常量：
 * <ul>
 *   <li>{@code EnergyComponent} 的容量参数 → 600 × 该档 EU（与 MI 同档能量输入仓一致）；</li>
 *   <li>{@code ConfigurableFluidStack.standardInputSlot/standardOutputSlot} 的容量参数 → 该档流体槽容量；</li>
 *   <li>{@code getType()} → 该变体自己的方块实体类型（覆写方法，基础仓回落 ME 注册的类型）。</li>
 * </ul>
 * 基础仓不在 {@link HatchVariants} 里，三处都回落到原值，行为完全不变。
 *
 * <h2>2. 物品堆叠升级（mi_oversize_hatch）</h2>
 * 注册 {@link StackUpgradeComponent} 与 {@link StackUpgradeSlotPanel}，
 * 并实现 {@link IStackSizeMultiplierUpgradable}：升级件变化时把 36 个物品槽的
 * 单格上限从 64 提到 {@code 64 × (1 + 升级件倍率)}。
 * 倍率本身随每个 ConfigurableItemStack 的 NBT 保存，重进世界不用重算。
 */
@Mixin(value = BridgeHatchEntity.class, remap = false)
public abstract class BridgeHatchEntityMixin extends MachineBlockEntity implements IStackSizeMultiplierUpgradable {

    @Shadow
    @Final
    private MIInventory inventory;

    @Unique
    private StackUpgradeComponent meparallel$stackUpgrades;

    public BridgeHatchEntityMixin(BEP bep, MachineGuiParameters guiParams, OrientationComponent.Params params) {
        super(bep, guiParams, params);
    }

    @ModifyArg(
            method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/machines/components/EnergyComponent;<init>(Lnet/minecraft/world/level/block/entity/BlockEntity;J)V"),
            index = 1
    )
    private long meparallel$energyCapacity(long capacity) {
        return HatchVariants.energyCapacity(this);
    }

    @ModifyArg(
            method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/inventory/ConfigurableFluidStack;standardInputSlot(J)Laztech/modern_industrialization/inventory/ConfigurableFluidStack;"),
            index = 0
    )
    private long meparallel$fluidInputCapacity(long capacity) {
        return HatchVariants.fluidSlotCapacity(this);
    }

    @ModifyArg(
            method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/inventory/ConfigurableFluidStack;standardOutputSlot(J)Laztech/modern_industrialization/inventory/ConfigurableFluidStack;"),
            index = 0
    )
    private long meparallel$fluidOutputCapacity(long capacity) {
        return HatchVariants.fluidSlotCapacity(this);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void meparallel$addStackUpgrades(CallbackInfo ci) {
        StackUpgradeComponent upgrades = new StackUpgradeComponent();
        this.meparallel$stackUpgrades = upgrades;
        this.registerComponents(upgrades);
        this.registerGuiComponent(new StackUpgradeSlotPanel(this).withUpgrades(upgrades));
        this.oversize$upgradeStackSize();
    }

    /**
     * 变体拥有自己的方块实体类型；基础仓仍然走 ME 注册的类型。
     *
     * <p>原来的做法是在构造里 @Redirect {@code HATCH_ENTITY.get()}，但那个调用在
     * {@code super(...)} 之前，Mixin 要求 pre-super 处理器为 static（拿不到 this），
     * 实测会直接报 {@code InvalidInjectionException}。改为覆写 {@code getType()}：
     * 原版只在 {@code getType()} 里用 {@code type} 字段，存档/同步/物品掉落都走这里。</p>
     */
    @Override
    public BlockEntityType<?> getType() {
        BlockEntityType<?> variant = HatchVariants.beType(this);
        // 基础仓构造里传的就是 HATCH_ENTITY.get()，这里等价回退，避免对父类字段做影子操作。
        return variant != null ? variant : ModernEnergistics.HATCH_ENTITY.get();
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
