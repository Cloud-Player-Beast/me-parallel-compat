package com.compat.meparallel.mirror;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 虚拟样板的本地缓存：把上游样板抄进本逻辑的两个私有表（父类 {@code pushPattern} 的
 * {@code patterns.contains(...)} 与阻断判定的 {@code patternInputs} 都要用），同时留一份
 * 快照供 {@link #snapshot()} 返回给 AE2。
 *
 * <h2>为什么必须「快照 + 脏标记 + 闸门」，而不是刷新时顺手发通知</h2>
 * AE2 的 {@code NetworkCraftingProviders} 在**构造 ProviderState 时就会调
 * {@code provider.getAvailablePatterns()}**，而 {@code ICraftingProvider.requestUpdate(...)}
 * 的整条链路正是「拆掉旧 ProviderState、重建新的」：
 *
 * <pre>
 * getAvailablePatterns()
 *  → updatePatterns()            ← 顺手 requestUpdate
 *    → CraftingService.refreshNodeCraftingProvider()
 *      → NetworkCraftingProviders.addProvider() → new ProviderState()
 *        → getAvailablePatterns()               ← 回到起点，无限递归
 * </pre>
 *
 * 0.3.1 放置镜像供应器必崩（{@code StackOverflowError: Readying AE2 block entity}）就是这条环。
 * 所以规则定死：
 * <ul>
 *   <li>{@link #refresh()} 只读写本地表，**绝不碰网络**，且可安全重入；</li>
 *   <li>网络通知只走 {@link #flush()}：只在样板集合真的变了时发一次，且通知链路里重入不再发；</li>
 *   <li>每次刷新都产出**新的 List 实例**，已经交给 AE2 的旧快照不会被就地改写。</li>
 * </ul>
 */
final class MirrorPatternCache {

    /** 本逻辑私有的样板表（AE2 {@code patterns} 字段）。 */
    private final Supplier<List<IPatternDetails>> table;
    /** 本逻辑私有的输入表（AE2 {@code patternInputs} 字段）。 */
    private final Supplier<Set<AEKey>> inputs;
    /** 上游解析（未绑定或上游未加载时为 {@code null}）。 */
    private final Supplier<MirrorTarget> upstream;
    /** 真正通知网络的回调（{@code ICraftingProvider.requestUpdate(mainNode)}）。 */
    private final Runnable notifier;

    /** 交给 AE2 的样板快照。每次刷新换新实例，绝不就地修改。 */
    private List<IPatternDetails> snapshot = new ArrayList<>();
    /** 刷新闸门：防止上游回调链把我们拖回自己身上。 */
    private boolean refreshing;
    /** 上次网络通知之后样板又变过。 */
    private boolean dirty;
    /** 通知闸门：通知链路里再进来就不再发第二次（历史 bug 的硬保险）。 */
    private boolean notifying;

    MirrorPatternCache(Supplier<List<IPatternDetails>> table,
                       Supplier<Set<AEKey>> inputs,
                       Supplier<MirrorTarget> upstream,
                       Runnable notifier) {
        this.table = table;
        this.inputs = inputs;
        this.upstream = upstream;
        this.notifier = notifier;
    }

    /** 最近一次刷新得到的样板快照（AE2 查询路径直接返回它）。 */
    List<IPatternDetails> snapshot() {
        return snapshot;
    }

    /** 是否正在刷新（查询路径重入时为 {@code true}）。 */
    boolean isRefreshing() {
        return refreshing;
    }

    /**
     * 从上游重算样板与输入表。**不发任何网络通知**，可安全重入。
     */
    void refresh() {
        if (refreshing) {
            return;
        }
        refreshing = true;
        try {
            List<IPatternDetails> patterns = table.get();
            Set<AEKey> patternInputs = inputs.get();
            patterns.clear();
            patternInputs.clear();

            List<IPatternDetails> next = new ArrayList<>();
            MirrorTarget master = upstream.get();
            if (master != null) {
                for (IPatternDetails details : master.availablePatterns()) {
                    next.add(details);
                    for (IPatternDetails.IInput input : details.getInputs()) {
                        for (GenericStack candidate : input.getPossibleInputs()) {
                            patternInputs.add(candidate.what().dropSecondary());
                        }
                    }
                }
            }

            // 父类内部只认自己的 patterns 表（pushPattern 的 contains 判定、轮转、sendList）。
            patterns.addAll(next);

            // 上游给的是同一批 IPatternDetails 实例，所以按引用比较即可判断“变了没有”。
            if (!next.equals(snapshot)) {
                snapshot = next;
                dirty = true;
            }
        } finally {
            refreshing = false;
        }
    }

    /**
     * 把“样板变了”这件事通知网络。只有真变了才发，且通知过程中重入不会发第二次。
     *
     * <p>只允许从**非查询路径**调用（库存变化回调、NBT 读入、周期同步）。
     */
    void flush() {
        if (!dirty || notifying || refreshing) {
            return;
        }
        dirty = false;
        notifying = true;
        try {
            notifier.run();
        } finally {
            notifying = false;
        }
    }
}
