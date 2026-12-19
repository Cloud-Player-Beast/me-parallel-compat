package com.compat.meparallel.mirror;

import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.parts.AEBasePart;
import com.compat.meparallel.compat.OptionalMods;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 镜像绑定工具。
 *
 * <ul>
 *   <li><b>右键</b>任意样板供应器（方块或线缆上的部件，AE2 / ExtendedAE / AdvancedAE / ME 各档）
 *       → 记为“上游”。</li>
 *   <li><b>右键</b>镜像件 → 绑定到记下的上游。</li>
 *   <li><b>潜行 + 右键</b>镜像件 → 解绑；<b>潜行 + 右键空气</b> → 清掉工具里记的上游。</li>
 * </ul>
 *
 * <h2>为什么“选上游”是普通右键，而不是潜行右键</h2>
 * modern-energistics 的 MI 样板供应器用**潜行右键**切换「锁住机器配方（保超频进度）」。
 * 0.3.x 的工具抢在方块之前把潜行右键吞掉，导致那个开关点不动（玩家报「失去功能」）。
 * 现在潜行右键一律 {@link InteractionResult#PASS} 交还给方块，工具的选中动作改到普通右键。
 *
 * <p>工具不认识具体是哪一档，统一通过 {@link MirrorProvider} 处理。
 * 不走 {@code useOn}：绑定必须抢在方块自己的 {@code useItemOn} 之前（扳手会被 AE2 拿去转向、
 * 记忆卡会导出设置），所以用 {@code onItemUseFirst}。
 */
public class MirrorBindingToolItem extends Item {

    private static final String TAG_SELECTED = "selectedMaster";

    public MirrorBindingToolItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos pos = context.getClickedPos();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return InteractionResult.PASS;
        }

        if (blockEntity instanceof MirrorProvider mirrorProvider) {
            return handleMirror(stack, level, player, mirrorProvider.mirror());
        }

        // 潜行右键非镜像件：一律交还给方块自己。
        // ME 的 MI 样板供应器用它切换「锁住配方（保超频进度）」，被工具吞掉就是玩家报的那个“失去功能”。
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        MasterBinding selected = resolveMasterBinding(blockEntity, context.getClickedFace());
        if (selected == null) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide) {
            setSelected(stack, new MasterLocation(level.dimension(), pos, selected.side()));
            player.displayClientMessage(
                    Component.translatable("message.me_parallel_compat.mirror.selected",
                            pos.getX(), pos.getY(), pos.getZ()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private InteractionResult handleMirror(ItemStack stack, Level level, Player player, MirrorSync mirror) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                boolean hadMaster = mirror.hasMaster();
                if (hadMaster) {
                    mirror.unbind();
                }
                player.displayClientMessage(
                        Component.translatable(hadMaster
                                ? "message.me_parallel_compat.mirror.unbound"
                                : "message.me_parallel_compat.mirror.not_bound"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        MasterLocation selected = getSelected(stack);
        if (selected == null) {
            if (!level.isClientSide) {
                MasterLocation current = mirror.getMasterLocation();
                player.displayClientMessage(
                        current == null
                                ? Component.translatable("message.me_parallel_compat.mirror.no_selection")
                                : Component.translatable("message.me_parallel_compat.mirror.bound_to",
                                        current.pos().getX(), current.pos().getY(), current.pos().getZ()), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            boolean resolved = mirror.bind(selected);
            player.displayClientMessage(
                    Component.translatable(resolved
                            ? "message.me_parallel_compat.mirror.bound"
                            : "message.me_parallel_compat.mirror.bound_pending"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide) {
            boolean had = getSelected(stack) != null;
            clearSelected(stack);
            player.displayClientMessage(
                    Component.translatable(had
                            ? "message.me_parallel_compat.mirror.selection_cleared"
                            : "message.me_parallel_compat.mirror.no_selection"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.modernenergistics.mirror_mi_binding_tool.tip.select")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.modernenergistics.mirror_mi_binding_tool.tip.bind")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.modernenergistics.mirror_mi_binding_tool.tip.unbind")
                .withStyle(ChatFormatting.GRAY));

        MasterLocation selected = getSelected(stack);
        if (selected == null) {
            tooltip.add(Component.translatable("item.modernenergistics.mirror_mi_binding_tool.unset")
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("item.modernenergistics.mirror_mi_binding_tool.selected")
                    .withStyle(ChatFormatting.AQUA)
                    .append(" ")
                    .append(selected.describe().withStyle(ChatFormatting.AQUA)));
        }
    }

    // ------------------------------------------------------------- 上游解析

    @Nullable
    private static MasterBinding resolveMasterBinding(BlockEntity blockEntity, Direction clickedFace) {
        if (blockEntity instanceof PatternProviderLogicHost) {
            // AE2 原生（含 ExtendedAE、modern-energistics 各档）的样板供应器始终可以作为上游
            return new MasterBinding(null);
        }
        // AdvancedAE 的样板供应器是可选上游：只有 advanced_ae 在场时才调用隔离辅助类，
        // 缺席时不会加载任何链接 AdvancedAE 类型的类，AE2 原生上游功能不受影响。
        if (OptionalMods.isLoaded(OptionalMods.ADVANCED_AE) && AdvancedAeCompat.isAdvancedHost(blockEntity)) {
            return new MasterBinding(null);
        }

        if (!(blockEntity instanceof IPartHost partHost)) {
            return null;
        }

        // 先看点击面，再全方向找一个唯一的样板供应器部件。
        IPart clicked = partHost.getPart(clickedFace);
        if (clicked instanceof PatternProviderLogicHost) {
            return new MasterBinding(partSide(clicked, clickedFace));
        }

        Direction found = null;
        for (Direction direction : Direction.values()) {
            IPart part = partHost.getPart(direction);
            if (!(part instanceof PatternProviderLogicHost)) {
                continue;
            }
            if (found != null) {
                // 一面线缆挂了多个样板供应器部件时无法判断，宁可拒绝也不猜。
                return null;
            }
            found = direction;
        }
        return found == null ? null : new MasterBinding(found);
    }

    private static Direction partSide(IPart part, Direction fallback) {
        return part instanceof AEBasePart basePart && basePart.getSide() != null ? basePart.getSide() : fallback;
    }

    // ------------------------------------------------------------- 工具存储

    private static void setSelected(ItemStack stack, MasterLocation location) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.put(TAG_SELECTED, location.toTag());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static void clearSelected(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(TAG_SELECTED)) {
            tag.remove(TAG_SELECTED);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    @Nullable
    private static MasterLocation getSelected(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.contains(TAG_SELECTED, Tag.TAG_COMPOUND)
                ? MasterLocation.fromTag(tag.getCompound(TAG_SELECTED))
                : null;
    }

    private record MasterBinding(@Nullable Direction side) {
    }
}
