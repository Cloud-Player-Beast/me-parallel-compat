package com.compat.meparallel.mixin;

import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import com.compat.meparallel.hatch.HatchVariants;
import dev.mehdi.modernenergistics.ModernEnergistics;
import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 给 modern-energistics 的 {@code me_io_hatch}（含 {@code ev_/superconductor_} 变体）做档位化：
 * 能量缓存 / 流体槽容量 / 方块实体类型。
 *
 * <p>原版 {@link BridgeHatchEntity} 的构造里把 600 × HV、1,024,000 mB、ME 自己的方块实体类型写死。
 * 这里在构造过程中按实际子类（{@link HatchVariants}）替换三处常量：
 * <ul>
 *   <li>{@code EnergyComponent} 的容量参数 → 600 × 该档 EU（与 MI 同档能量输入仓一致）；</li>
 *   <li>{@code ConfigurableFluidStack.standardInputSlot/standardOutputSlot} 的容量参数 → 该档流体槽容量；</li>
 *   <li>{@code getType()} → 该变体自己的方块实体类型（覆写方法，基础仓回落 ME 注册的类型）。</li>
 * </ul>
 * 基础仓不在 {@link HatchVariants} 里，三处都回落到原值，行为完全不变。
 *
 * <p><b>恒载核心混入</b>：只依赖必需前置（MI / ME），始终应用。
 * {@code mi_oversize_hatch} 的物品堆叠升级已拆到独立可选混入
 * {@link BridgeHatchStackUpgradeMixin}，由 {@code OptionalMixinPlugin} 按该模组是否在场决定是否应用；
 * 本类不再引用任何 {@code mi_oversize_hatch} 类型，缺席时变体仓的档位容量/类型仍照常生效。
 */
@Mixin(value = BridgeHatchEntity.class, remap = false)
public abstract class BridgeHatchEntityMixin extends MachineBlockEntity {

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
}
