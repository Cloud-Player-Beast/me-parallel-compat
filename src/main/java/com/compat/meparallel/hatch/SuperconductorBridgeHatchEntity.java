package com.compat.meparallel.hatch;

import dev.mehdi.modernenergistics.block.BridgeHatchEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 超导压档 me_io_hatch。
 *
 * <p>数值差异由 {@code BridgeHatchEntityMixin} 在 {@link BridgeHatchEntity} 构造时按实际子类改写：
 * 能量缓存 600 × 128,000,000 EU，流体槽 16,384,000 mB，可接 ≤ 超导压的电缆。</p>
 */
public class SuperconductorBridgeHatchEntity extends BridgeHatchEntity {
    public SuperconductorBridgeHatchEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }
}
