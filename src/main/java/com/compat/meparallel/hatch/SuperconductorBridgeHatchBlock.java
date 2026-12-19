package com.compat.meparallel.hatch;

import com.mojang.serialization.MapCodec;
import dev.mehdi.modernenergistics.block.BridgeHatchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;

/** 超导压档 me_io_hatch 的方块壳；实体见 {@link SuperconductorBridgeHatchEntity}。 */
public class SuperconductorBridgeHatchBlock extends BridgeHatchBlock {
    public static final MapCodec<SuperconductorBridgeHatchBlock> CODEC =
            simpleCodec(SuperconductorBridgeHatchBlock::new);

    public SuperconductorBridgeHatchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SuperconductorBridgeHatchEntity(pos, state);
    }
}
