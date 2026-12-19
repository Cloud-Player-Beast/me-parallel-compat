package com.compat.meparallel.mirror;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import com.compat.meparallel.mixin.PatternProviderLogicAccessor;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/**
 * 镜像 MI 样板供应器（单档）的 AE2 样板逻辑：**零样板槽 + 虚拟样板**。
 *
 * <h2>为什么这样做</h2>
 * 早先的实现把上游样板 {@code ItemStack} 复制进自己的样板库存 —— AE2 的面板是从
 * {@code logic.getPatternInv()} 建槽位的，于是玩家能把副本取出来：处理样板直接白送一份，
 * 取出来的还会退化成空白样板。现在样板库存固定 0 槽，样板只存在于内存里的
 * {@code patterns}/{@code patternInputs} 两个表（由 {@link PatternProviderLogicAccessor} 拿到），
 * 每次需要时从上游现取（见 {@link MirrorPatternCache}）：
 * <ul>
 *   <li>{@link #getAvailablePatterns()} —— **静默**刷新后返回快照，绝不发网络通知；</li>
 *   <li>{@link #updatePatterns()} —— 刷新，并且只在样板集合真的变了时发一次 {@code requestUpdate}；</li>
 *   <li>{@link #pushPattern} —— 先静默刷新，再走父类原逻辑（父类会用 {@code patterns.contains(details)} 校验）。</li>
 * </ul>
 * 也就是说：面板没有样板槽、拆机没有样板可掉、上游一改就跟着变，不存在“取出来一份”的路径。
 *
 * <h2>为什么查询路径不能发通知（0.3.1 崩服根因）</h2>
 * AE2 构造 ProviderState 时会调 {@code getAvailablePatterns()}，而 {@code requestUpdate} 的
 * 整条链路就是重建 ProviderState —— 在查询路径里发通知等于自己调自己，直接
 * {@code StackOverflowError}。细节与规则见 {@link MirrorPatternCache} 的类注释。
 *
 * <p>主供应器定位本身也存这里（AE2 会调 {@code writeToNBT/readFromNBT}），实体侧不用再管持久化。
 */
public class MirrorLogic extends PatternProviderLogic implements MirrorLogicHost {

    private final IManagedGridNode mainNode;
    private final MirrorSync mirror;
    private final MirrorPatternCache cache;

    public MirrorLogic(IManagedGridNode mainNode, PatternProviderLogicHost host) {
        // 0 槽：样板虚拟化，面板上不会出现任何样板槽位
        super(mainNode, host, 0);
        this.mainNode = mainNode;
        this.mirror = new MirrorSync(MirrorTarget.of(host));
        this.cache = new MirrorPatternCache(this::ownedPatterns, this::ownedPatternInputs, this.mirror::upstream,
                () -> ICraftingProvider.requestUpdate(this.mainNode));
    }

    @Override
    public MirrorSync mirror() {
        return mirror;
    }

    /**
     * 优先级跟随上游（AE2CS 的做法）：读的时候现问上游，而不是定期把数字抄过来。
     * 这样上游改优先级立刻生效，也不存在两份数字打架。
     */
    @Override
    public int getPriority() {
        MirrorTarget upstream = mirror.upstream();
        return upstream != null ? upstream.priority() : super.getPriority();
    }

    @Override
    public int getPatternPriority() {
        return getPriority();
    }

    private List<IPatternDetails> ownedPatterns() {
        return ((PatternProviderLogicAccessor) this).mepa$patterns();
    }

    private Set<AEKey> ownedPatternInputs() {
        return ((PatternProviderLogicAccessor) this).mepa$patternInputs();
    }

    /**
     * 样板可能需要重算、且**允许**通知网络的地方：AE2 的库存变化回调、NBT 读入、周期同步。
     * 刷新重入（即从查询路径绕回来）时直接返回，把通知权留给最外层。
     */
    @Override
    public void updatePatterns() {
        cache.refresh();
        cache.flush();
    }

    /**
     * AE2 的查询路径：只静默刷新并返回快照。
     *
     * <p>这里**绝对不能**调 {@code requestUpdate} —— 调用方多半正处在重建 ProviderState 的过程中。
     */
    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        cache.refresh();
        return cache.snapshot();
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        // 上游可能刚改过样板，推之前先对齐（静默），否则父类的 patterns.contains 会漏判
        cache.refresh();
        return super.pushPattern(patternDetails, inputHolder);
    }

    @Override
    public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeToNBT(tag, registries);
        mirror.save(tag);
    }

    @Override
    public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.readFromNBT(tag, registries);
        mirror.load(tag);
        // 此时节点多半还没进网，刷新即可；变化会由周期同步补发通知。
        cache.refresh();
    }
}
