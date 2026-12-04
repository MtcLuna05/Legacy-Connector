package legacyconnector.v1_12_2.net.minecraftforge.registries;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.ObjectIntIdentityMap;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122;

/** Forge's state registry is indexed by (block registry id << 4) | metadata. */
public final class BlockStateIdMap1122 extends ObjectIntIdentityMap<IBlockState> {
    private record Entry(IBlockState state, int id) {}
    private record Snapshot(List<Block> blocks, long blockIdRevision, List<Entry> additions, IdentityHashMap<IBlockState, Integer> ids,
            TreeMap<Integer, IBlockState> states) {}

    private volatile List<Entry> additions = List.of();
    private volatile Snapshot cached;
    private static final java.util.concurrent.atomic.AtomicInteger failures = new java.util.concurrent.atomic.AtomicInteger();

    @Override public synchronized void put(IBlockState state, int id) {
        if (state == null || id < 0) throw new IllegalArgumentException("Invalid block state or id");
        var next = new ArrayList<>(additions);
        next.add(new Entry(state, id));
        additions = List.copyOf(next);
    }

    private static void add(IdentityHashMap<IBlockState, Integer> ids, TreeMap<Integer, IBlockState> states, IBlockState state, int id) {
        ids.put(state, id);
        states.put(id, state);
    }

    /** Reproduce Forge's registration order, including its vanilla state exceptions. */
    static void mcc$addBlock(IdentityHashMap<IBlockState, Integer> ids, TreeMap<Integer, IBlockState> states, Block block, int blockId) {
        if (block.getRegistryName() != null && block.getRegistryName().toString().equals("minecraft:tripwire")) {
            for (int meta = 0; meta < 15; meta++) {
                IBlockState state = block.getStateFromMeta(meta);
                if (state != null) add(ids, states, state, blockId << 4 | meta);
            }
        }
        boolean[] used = new boolean[16];
        for (IBlockState state : block.getBlockState().getValidStates()) {
            int meta = block.getMetaFromState(state);
            used[meta] = true;
            add(ids, states, state, blockId << 4 | meta);
        }
        for (int meta = 0; meta < used.length; meta++) {
            if (block.getClass() == legacyconnector.v1_12_2.net.minecraft.block.BlockObserver.class) break;
            if (!used[meta]) continue;
            IBlockState canonical = block.getStateFromMeta(meta);
            if (canonical != null) add(ids, states, canonical, blockId << 4 | meta);
        }
    }

    private Snapshot snapshot() {
        List<Block> blocks = Registries1122.BLOCKS.getValues();
        long blockIdRevision = Registries1122.BLOCKS.mcc$idRevision();
        List<Entry> extra = additions;
        Snapshot previous = cached;
        if (previous != null && previous.blocks == blocks && previous.blockIdRevision == blockIdRevision && previous.additions == extra) return previous;
        var ids = new IdentityHashMap<IBlockState, Integer>();
        var states = new TreeMap<Integer, IBlockState>();
        for (Block block : blocks) {
            int blockId = Registries1122.BLOCKS.getID(block);
            if (blockId < 0) continue;
            try {
                mcc$addBlock(ids, states, block, blockId);
            } catch (RuntimeException | LinkageError e) {
                if (failures.getAndIncrement() < 5) {
                    org.slf4j.LoggerFactory.getLogger("LegacyConnector/Blocks").warn("Could not enumerate states of {}: {}", block.getRegistryName(), e.toString());
                }
            }
        }
        for (Entry entry : extra) add(ids, states, entry.state, entry.id);
        Snapshot next = new Snapshot(blocks, blockIdRevision, extra, ids, states);
        cached = next;
        return next;
    }

    @Override public int get(IBlockState state) { return snapshot().ids.getOrDefault(state, -1); }
    @Override public IBlockState getByValue(int id) { return snapshot().states.get(id); }
    @Override public int size() { return snapshot().ids.size(); }
    @Override public Iterator<IBlockState> iterator() { return java.util.Collections.unmodifiableCollection(snapshot().states.values()).iterator(); }
}
