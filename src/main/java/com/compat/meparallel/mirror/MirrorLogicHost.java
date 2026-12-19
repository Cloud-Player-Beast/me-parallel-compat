package com.compat.meparallel.mirror;

/**
 * 镜像逻辑的公共出口：镜像供应器的逻辑类实现它，实体只需把 {@code getLogic()} 转成它。
 */
public interface MirrorLogicHost {

    MirrorSync mirror();
}
