package com.compat.meparallel.hatch;

import appeng.api.AECapabilities;
import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.EnergyApi;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import aztech.modern_industrialization.machines.models.MachineCasings;
import aztech.modern_industrialization.util.Simulation;
import com.compat.meparallel.MeParallelCompat;
import dev.mehdi.modernenergistics.ModernEnergistics;
import dev.mehdi.modernenergistics.block.BridgeHatchBlock;
import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import dev.mehdi.modernenergistics.core.DispatchTarget;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities.FluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities.ItemHandler;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * modern-energistics 的 {@code me_io_hatch} 的高压变体。
 *
 * <ul>
 *   <li>{@code modernenergistics:ev_me_io_hatch} —— 超高压（EV）档：能量缓存 600 × 8192 = 4,915,200 EU，
 *       流体槽 4,096,000 mB；</li>
 *   <li>{@code modernenergistics:superconductor_me_io_hatch} —— 超导压档：能量缓存
 *       600 × 128,000,000 = 76,800,000,000 EU，流体槽 16,384,000 mB。</li>
 * </ul>
 *
 * <p>两者都复用 {@link BridgeHatchEntity} 的整套逻辑（18 入 + 18 出物品槽、8 + 8 流体槽、
 * 形状匹配、锁配方、输出回流），只是方块实体子类不同：
 * {@code BridgeHatchEntityMixin} 在构造时按实际子类改写
 * 能量容量、流体槽容量与方块实体类型。基础仓 {@code me_io_hatch} 的数值不变
 * （600 × HV = 614,400 EU，流体槽 1,024,000 mB）。</p>
 *
 * <p>方块/物品仍注册在 {@code modernenergistics:} 命名空间（与 ME 自带的仓同源），
 * 这样 {@code HatchFlagsMixin} 对 {@code combined_io} 仓类型的放行规则、形状预览、
 * 创造模式标签页都自动生效。</p>
 */
public final class HatchVariants {

    /** 一个变体的全部差异点。能量缓存 = 600 × tier EU，与 MI 同档能量输入仓一致。 */
    public record Variant(String id, CableTier tier, long fluidSlotCapacity) {
        public long energyCapacity() {
            return 600L * tier.getEu();
        }
    }

    public static final Variant EV = new Variant("ev_me_io_hatch", CableTier.EV, 4_096_000L);
    public static final Variant SUPERCONDUCTOR =
            new Variant("superconductor_me_io_hatch", CableTier.SUPERCONDUCTOR, 16_384_000L);

    private static final Map<Class<?>, Variant> VARIANTS = new IdentityHashMap<>();
    private static final Map<Class<?>, Supplier<BlockEntityType<?>>> TYPES = new IdentityHashMap<>();

    private HatchVariants() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        // me_io_hatch 的「未入多方块」外观：把原版整张贴图注册成一个 MI 机壳，
        // 这样 machine 模型的 base casing 就是原贴图，内圈叠加层再画上去 —— 逐像素等于原图。
        registerCasing("me_io_hatch_base");
        register(EV, EvBridgeHatchEntity.class, EvBridgeHatchBlock::new, EvBridgeHatchEntity::new);
        register(SUPERCONDUCTOR, SuperconductorBridgeHatchEntity.class,
                SuperconductorBridgeHatchBlock::new, SuperconductorBridgeHatchEntity::new);
        modEventBus.addListener(HatchVariants::registerCapabilities);
        MeParallelCompat.LOGGER.info(
                "[me_parallel_compat] 已注册 me_io_hatch 变体：{}（{} EU / {} mB）与 {}（{} EU / {} mB）",
                EV.id(), EV.energyCapacity(), EV.fluidSlotCapacity(),
                SUPERCONDUCTOR.id(), SUPERCONDUCTOR.energyCapacity(), SUPERCONDUCTOR.fluidSlotCapacity());
    }

    private static <B extends BridgeHatchBlock, E extends BridgeHatchEntity> void register(
            Variant variant,
            Class<E> entityClass,
            Function<BlockBehaviour.Properties, B> blockFactory,
            BlockEntityType.BlockEntitySupplier<E> entityFactory
    ) {
        DeferredBlock<B> block = ModernEnergistics.BLOCKS.register(
                variant.id(),
                () -> blockFactory.apply(BlockBehaviour.Properties.of().strength(4.0F).sound(SoundType.METAL))
        );
        DeferredHolder<BlockEntityType<?>, BlockEntityType<E>> type = ModernEnergistics.ENTITIES.register(
                variant.id(),
                () -> BlockEntityType.Builder.of(entityFactory, block.get()).build(null)
        );
        ModernEnergistics.ITEMS.registerSimpleBlockItem(block);

        registerCasing(variant.id() + "_base");
        VARIANTS.put(entityClass, variant);
        TYPES.put(entityClass, () -> type.get());
    }

    /** 注册一个 MI 机壳；模型文件放在 assets/modernenergistics/models/machine_casing/&lt;name&gt;.json。 */
    private static void registerCasing(String name) {
        MachineCasings.create(ModernEnergistics.id(name), "ME I/O Hatch Base");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (Map.Entry<Class<?>, Variant> entry : VARIANTS.entrySet()) {
            Supplier<BlockEntityType<?>> holder = TYPES.get(entry.getKey());
            if (holder == null) {
                continue;
            }
            Variant variant = entry.getValue();
            BlockEntityType<?> type = holder.get();
            BlockEntityType raw = type;

            // 注意：不能沿用 ME 给基础仓注册的 energyInput()，它的 canConnect 写死 HV。
            event.registerBlockEntity(EnergyApi.SIDED, raw, (be, side) -> energyOf((BridgeHatchEntity) be, variant));
            event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, raw,
                    (be, side) -> new DispatchTarget(((BridgeHatchEntity) be)::bridge, be.getBlockPos()));
            event.registerBlockEntity(ItemHandler.BLOCK, raw,
                    (be, side) -> ((BridgeHatchEntity) be).getInventory().itemStorage.itemHandler);
            event.registerBlockEntity(FluidHandler.BLOCK, raw,
                    (be, side) -> ((BridgeHatchEntity) be).getInventory().fluidStorage.fluidHandler);
        }
    }

    private static MIEnergyStorage energyOf(BridgeHatchEntity hatch, Variant variant) {
        EnergyComponent energy = hatch.getEnergyComponent();
        return new MIEnergyStorage.NoExtract() {
            @Override
            public long receive(long amount, boolean simulate) {
                return energy.insertEu(amount, simulate ? Simulation.SIMULATE : Simulation.ACT);
            }

            @Override
            public boolean canReceive() {
                return true;
            }

            @Override
            public long getAmount() {
                return energy.getEu();
            }

            @Override
            public long getCapacity() {
                return energy.getCapacity();
            }

            @Override
            public boolean canConnect(CableTier tier) {
                return tier.compareTo(variant.tier()) <= 0;
            }
        };
    }

    /** 方块实体构造时用：按实际类找出变体；基础仓返回 {@code null}。 */
    public static Variant variantOf(Object hatch) {
        return VARIANTS.get(hatch.getClass());
    }

    /** 基础仓保持 ME 原值：600 × HV。 */
    public static long energyCapacity(Object hatch) {
        Variant variant = variantOf(hatch);
        return variant == null ? 600L * CableTier.HV.getEu() : variant.energyCapacity();
    }

    /** 基础仓保持 ME 原值：1,024,000 mB。 */
    public static long fluidSlotCapacity(Object hatch) {
        Variant variant = variantOf(hatch);
        return variant == null ? BridgeHatchEntity.TANK_CAPACITY : variant.fluidSlotCapacity();
    }

    /** 变体自己的方块实体类型；基础仓返回 {@code null}（调用方回落到 ME 原生类型）。 */
    public static BlockEntityType<?> beType(Object hatch) {
        Supplier<BlockEntityType<?>> holder = TYPES.get(hatch.getClass());
        return holder == null ? null : holder.get();
    }

    /** 只有一个方块实体类型、供 {@code BlockEntityType.Builder.of} 之外的场合引用。 */
    public static BlockEntityType<?> beTypeOf(Class<? extends BlockEntity> entityClass) {
        Supplier<BlockEntityType<?>> holder = TYPES.get(entityClass);
        return holder == null ? null : holder.get();
    }
}
