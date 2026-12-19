package com.compat.meparallel.hatch;

import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 超高压（EV）档 me_io_hatch。
 *
 * <p>数值差异由 {@code BridgeHatchEntityMixin} 在 {@link BridgeHatchEntity} 构造时按实际子类改写：
 * 能量缓存 600 × 8192 EU，流体槽 4,096,000 mB，可接 ≤ EV 的电缆。</p>
 */
public class EvBridgeHatchEntity extends BridgeHatchEntity {
    public EvBridgeHatchEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }
}
