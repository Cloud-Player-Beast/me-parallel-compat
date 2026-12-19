package com.compat.meparallel.mirror;

/**
 * 标记接口：镜像供应器实现它，供绑定工具与“禁止链式镜像”的判定使用。
 * 有了它，绑定工具不必枚举具体实现类。
 */
public interface MirrorProvider {

    MirrorSync mirror();
}
