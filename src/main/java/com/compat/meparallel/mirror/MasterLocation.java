package com.compat.meparallel.mirror;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * 镜像供应器的“上游（主）供应器”坐标。
 *
 * <p>{@code side} 非空表示主供应器是装在 ME 线缆上的**部件**（{@code IPartHost} 的某个面），
 * 为空表示主供应器是**方块实体**。
 */
public record MasterLocation(ResourceKey<Level> dimension, BlockPos pos, @Nullable Direction side) {

    public MasterLocation {
        pos = Objects.requireNonNull(pos, "pos").immutable();
    }

    public GlobalPos asGlobalPos() {
        return GlobalPos.of(dimension, pos);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", dimension.location().toString());
        tag.putLong("pos", pos.asLong());
        if (side != null) {
            tag.putString("side", side.getSerializedName());
        }
        return tag;
    }

    @Nullable
    public static MasterLocation fromTag(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains("dimension", Tag.TAG_STRING) || !tag.contains("pos", Tag.TAG_LONG)) {
            return null;
        }

        ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("dimension"));
        if (dimensionId == null) {
            return null;
        }

        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        Direction side = tag.contains("side", Tag.TAG_STRING) ? Direction.byName(tag.getString("side")) : null;
        return new MasterLocation(dimension, BlockPos.of(tag.getLong("pos")), side);
    }

    public MutableComponent describe() {
        MutableComponent text = Component.translatable("message.me_parallel_compat.mirror.pos",
                pos.getX(), pos.getY(), pos.getZ());
        if (side != null) {
            text.append(Component.literal(" [" + side.getSerializedName() + "]"));
        }
        return text;
    }

    public boolean sameBlock(MasterLocation other) {
        return dimension.equals(other.dimension) && pos.equals(other.pos) && side == other.side;
    }
}
