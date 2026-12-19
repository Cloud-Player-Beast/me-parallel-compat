package com.compat.meparallel.compat;

import java.net.URL;
import net.neoforged.fml.ModList;

/**
 * 可选前置探测工具。
 *
 * <p>本类只依赖 NeoForge 的 {@link ModList} 与纯资源查找，不引用任何可选模组的类型，
 * 也不使用 {@code Class.forName}/{@code loadClass} 加载游戏或模组类。
 */
public final class OptionalMods {

    public static final String ADVANCED_AE = "advanced_ae";
    public static final String MI_OVERSIZE_HATCH = "mi_oversize_hatch";
    public static final String TESSERACT_API = "tesseract_api";
    public static final String THUNDERBOLT = "thunderbolt";

    private OptionalMods() {
    }

    /**
     * 运行期门控用：查询模组是否已加载；ModList 尚不可用时按未加载处理（返回 false）。
     * 只调用 FML 的模组列表 API，不解析任何可选模组自己的类。
     */
    public static boolean isLoaded(String modId) {
        try {
            ModList list = ModList.get();
            return list != null && list.isLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Mixin 配置插件专用（Mixin prepare/select 阶段）：**只按 class 资源是否存在探测**。
     *
     * <p><b>历史教训（0.21.0 实机阻断）：</b>旧实现曾回退到
     * {@code Class.forName(probe, false, loader)}。即使 {@code initialize=false}，它仍会把目标类
     * 真正 define/load 进 JVM；Mixin 插件在其它模组的混入之前运行，于是把 Tesseract 的
     * {@code AbstractModularCrafterComponent} 提前加载，导致第三方（miei）的
     * {@code tesseract.ModularCrafterComponentAccessor} 在 PREPARE 阶段抛
     * {@code MixinTargetAlreadyLoadedException}，整个游戏启动崩溃。
     *
     * <p>现在只用 {@code ClassLoader.getResource("a/b/C.class")}：只查 jar/classpath 里的
     * 资源条目，不请求 JVM 定义类、不触发 {@code <clinit>}、不加载/链接任何目标类。
     * 0.21.1 起本类不存在 {@code Class.forName} 调用。
     *
     * @param probeClassName 代表类的全限定名（点分），只用于拼资源路径，不会被加载
     * @return 资源存在时为 true；任何异常或 null 加载器都按不存在处理（该可选混入不应用）
     */
    public static boolean isPresent(String probeClassName) {
        if (probeClassName == null || probeClassName.isEmpty()) {
            return false;
        }
        String resource = probeClassName.replace('.', '/') + ".class";
        try {
            ClassLoader loader = OptionalMods.class.getClassLoader();
            if (loader != null && loader.getResource(resource) != null) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            if (context != null && context != OptionalMods.class.getClassLoader()
                    && context.getResource(resource) != null) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            URL fallback = ClassLoader.getSystemResource(resource);
            return fallback != null;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
