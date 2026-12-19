package com.compat.meparallel.hatch;

import com.mojang.serialization.MapCodec;
import dev.mehdi.modernenergistics.block.BridgeHatchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;

/** 超高压（EV）档 me_io_hatch 的方块壳；实体见 {@link EvBridgeHatchEntity}。 */
public class EvBridgeHatchBlock extends BridgeHatchBlock {
    public static final MapCodec<EvBridgeHatchBlock> CODEC = simpleCodec(EvBridgeHatchBlock::new);

    public EvBridgeHatchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EvBridgeHatchEntity(pos, state);
    }
}
