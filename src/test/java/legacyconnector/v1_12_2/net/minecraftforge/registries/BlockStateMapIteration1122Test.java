package legacyconnector.v1_12_2.net.minecraftforge.registries;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122;

class BlockStateMapIteration1122Test {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final PropertyInteger META = PropertyInteger.create("metadata", 0, 3);

    @Test
    void stateCacheFollowsDirectNumericIndexChanges() throws Exception {
        var block = new FourStateBlock();
        var name = new ResourceLocation("test", "state_map_numeric_change");
        block.setRegistryName(name);
        Registries1122.BLOCKS.registerVanilla(block);
        int originalId = Registries1122.BLOCKS.getID(block);
        var field = ForgeRegistry.class.getDeclaredField("ids");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var ids = (com.google.common.collect.BiMap<Integer, Block>) field.get(Registries1122.BLOCKS);
        int movedId = 30000;
        while (ids.containsKey(movedId)) movedId++;
        try {
            var state = block.getStateFromMeta(2);
            assertEquals((originalId << 4) | 2, Block.BLOCK_STATE_IDS.get(state));
            ids.forcePut(movedId, block);
            assertEquals((movedId << 4) | 2, Block.BLOCK_STATE_IDS.get(state));
            assertSame(state, Block.BLOCK_STATE_IDS.getByValue((movedId << 4) | 2));
        } finally {
            ids.forcePut(originalId, block);
            Registries1122.BLOCKS.remove(name);
        }
    }

    private static class FourStateBlock extends Block {
        FourStateBlock() { super(Material.ROCK); }
        @Override public BlockStateContainer createBlockState() { return new BlockStateContainer(this, META); }
        @Override public int getMetaFromState(IBlockState state) { return state.getValue(META); }
        @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(META, meta & 3); }
    }

    @Test
    void snapshotsRegisteredStatesAndTheirCanonicalMetadata() {
        var block = new FourStateBlock();
        var name = new ResourceLocation("test", "state_map_iteration");
        block.setRegistryName(name);
        Registries1122.BLOCKS.registerVanilla(block);
        try {
            var gameData = GameData.getBlockStateIDMap();
            assertSame(Block.BLOCK_STATE_IDS, gameData);
            List<IBlockState> all = new ArrayList<>();
            gameData.forEach(all::add);
            List<IBlockState> ours = all.stream().filter(s -> s.getBlock() == block).toList();
            assertEquals(4, ours.size());
            for (int meta = 0; meta < 4; meta++) {
                IBlockState state = block.getStateFromMeta(meta);
                assertTrue(ours.contains(state));
                assertSame(state, gameData.getByValue(gameData.get(state)));
                assertEquals((Block.getIdFromBlock(block) << 4) | meta, gameData.get(state));
                assertEquals(Block.getIdFromBlock(block) + (meta << 12), Block.getStateId(state));
            }
            assertEquals(all, java.util.stream.StreamSupport.stream(Block.BLOCK_STATE_IDS.spliterator(), false).toList());
            var snapshot = gameData.iterator();
            Registries1122.BLOCKS.remove(name);
            List<IBlockState> oldSnapshot = new ArrayList<>();
            snapshot.forEachRemaining(oldSnapshot::add);
            assertTrue(oldSnapshot.stream().anyMatch(s -> s.getBlock() == block));
            assertFalse(java.util.stream.StreamSupport.stream(gameData.spliterator(), false).anyMatch(s -> s.getBlock() == block));
        } finally {
            Registries1122.BLOCKS.remove(name);
        }
    }
    private static final PropertyInteger SPARSE = PropertyInteger.create("sparse", 0, 1);
    private static final legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool FLAG =
            legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool.create("flag");

    private static class CollidingBlock extends Block {
        CollidingBlock() { super(Material.ROCK); }
        @Override public BlockStateContainer createBlockState() { return new BlockStateContainer(this, SPARSE, FLAG); }
        @Override public int getMetaFromState(IBlockState state) { return state.getValue(SPARSE) * 2; }
        @Override public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(SPARSE, meta / 2).withProperty(FLAG, false);
        }
    }

    @Test
    void sparseIdsAndStatesSharingMetadataHaveForgeMapSemantics() {
        var block = new CollidingBlock();
        var name = new ResourceLocation("test", "colliding_state_map");
        block.setRegistryName(name);
        int before = Block.BLOCK_STATE_IDS.size();
        Registries1122.BLOCKS.registerVanilla(block);
        try {
            var map = GameData.getBlockStateIDMap();
            int base = Block.getIdFromBlock(block) << 4;
            assertEquals(before + 4, map.size());
            for (int meta : new int[] {0, 2}) {
                IBlockState canonical = block.getStateFromMeta(meta);
                IBlockState alternate = canonical.withProperty(FLAG, true);
                assertEquals(base | meta, map.get(canonical));
                assertEquals(base | meta, map.get(alternate));
                assertSame(canonical, map.getByValue(base | meta));
            }
            assertNull(map.getByValue(base | 1));
            assertEquals(2, java.util.stream.StreamSupport.stream(map.spliterator(), false).filter(s -> s.getBlock() == block).count());
        } finally {
            Registries1122.BLOCKS.remove(name);
        }
    }

    @Test
    void explicitPutUpdatesIdentityAndNumericSlots() {
        var block = new FourStateBlock();
        var first = block.getStateFromMeta(0);
        var second = block.getStateFromMeta(1);
        var map = new BlockStateIdMap1122();
        int before = map.size();
        map.put(first, 1234567);
        map.put(second, 1234567);
        assertEquals(before + 2, map.size());
        assertEquals(1234567, map.get(first));
        assertEquals(1234567, map.get(second));
        assertSame(second, map.getByValue(1234567));
        assertThrows(UnsupportedOperationException.class, () -> {
            var iterator = map.iterator();
            iterator.next();
            iterator.remove();
        });
    }

    @Test
    void localPalettesUseForgeRegistryIdsOnTheWire() {
        var block = new FourStateBlock();
        var name = new ResourceLocation("test", "palette_wire_ids");
        block.setRegistryName(name);
        Registries1122.BLOCKS.registerVanilla(block);
        try {
            var state = block.getStateFromMeta(2);
            int forgeId = (Block.getIdFromBlock(block) << 4) | 2;
            assertNotEquals(Block.getStateId(state), forgeId);
            for (var palette : List.<legacyconnector.v1_12_2.net.minecraft.world.chunk.IBlockStatePalette>of(
                    new legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStatePaletteLinear(4, (bits, value) -> 0),
                    new legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStatePaletteHashMap(5, (bits, value) -> 0))) {
                palette.idFor(state);
                var wire = new legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
                try {
                    palette.write(wire);
                    assertEquals(1 + legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer.getVarIntSize(forgeId), palette.getSerializedSize());
                    assertEquals(palette.getSerializedSize(), wire.readableBytes());
                    assertEquals(1, wire.readVarInt());
                    assertEquals(forgeId, wire.readVarInt());
                    assertFalse(wire.isReadable());
                    wire.clear();
                    wire.writeVarInt(1);
                    wire.writeVarInt(forgeId);
                    palette.read(wire);
                    assertSame(state, palette.getBlockState(0));
                } finally { wire.release(); }
            }
        } finally { Registries1122.BLOCKS.remove(name); }
    }

    private static final PropertyInteger VARIANT = PropertyInteger.create("variant", 0, 15);
    private static final PropertyInteger EXTRA = PropertyInteger.create("extra", 0, 15);
    private static class ManyStateBlock extends Block {
        ManyStateBlock() { super(Material.ROCK); }
        @Override public BlockStateContainer createBlockState() { return new BlockStateContainer(this, VARIANT, EXTRA, FLAG); }
        @Override public int getMetaFromState(IBlockState state) { return state.getValue(VARIANT); }
        @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(VARIANT, meta); }
    }

    @Test
    void globalPaletteKeepsNineBitDiscriminatorWithCollidingStates() {
        var block = new ManyStateBlock();
        var name = new ResourceLocation("test", "global_palette_collisions");
        block.setRegistryName(name);
        Registries1122.BLOCKS.registerVanilla(block);
        try {
            var section = new legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStateContainer();
            var states = block.getBlockState().getValidStates();
            assertTrue(states.size() > 256);
            for (int i = 0; i < 4096; i++) section.set(i, states.get(i % states.size()));
            int bits = legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStateContainer.mcc$get$bits(section);
            assertTrue(bits >= 9);
            var palette = legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStateContainer.mcc$get$palette(section);
            assertSame(legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStateContainer.REGISTRY_BASED_PALETTE, palette);
            var storage = legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStateContainer.mcc$get$storage(section);
            // Simulate the 1.12 section receiver's bit-width discriminator and packet fields.
            var wire = new legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
            try {
                wire.writeByte(bits);
                palette.write(wire);
                wire.writeLongArray(storage.getBackingLongArray());
                int receivedBits = wire.readUnsignedByte();
                assertTrue(receivedBits > 8, "the receiver must select its registry palette");
                var receiver = new legacyconnector.v1_12_2.net.minecraft.world.chunk.BlockStatePaletteRegistry();
                receiver.read(wire);
                var receivedStorage = new legacyconnector.v1_12_2.net.minecraft.util.BitArray(receivedBits, 4096);
                wire.readLongArray(receivedStorage.getBackingLongArray());
                assertFalse(wire.isReadable());
                for (int i = 0; i < states.size(); i++) {
                    int expectedId = (Block.getIdFromBlock(block) << 4) | block.getMetaFromState(states.get(i));
                    assertEquals(expectedId, receivedStorage.getAt(i));
                    assertSame(block.getStateFromMeta(expectedId & 15), receiver.getBlockState(receivedStorage.getAt(i)));
                }
            } finally { wire.release(); }
        } finally { Registries1122.BLOCKS.remove(name); }
    }

    private static class ObserverSubclass extends legacyconnector.v1_12_2.net.minecraft.block.BlockObserver {
        @Override public IBlockState getStateFromMeta(int meta) { return super.getStateFromMeta(meta ^ 8); }
    }

    @Test
    void forgeVanillaTripwireAndObserverRegistrationExceptions() {
        var tripwire = new FourStateBlock();
        tripwire.setRegistryName("minecraft", "tripwire");
        var ids = new java.util.IdentityHashMap<IBlockState, Integer>();
        var slots = new java.util.TreeMap<Integer, IBlockState>();
        BlockStateIdMap1122.mcc$addBlock(ids, slots, tripwire, 2);
        for (int meta = 0; meta < 15; meta++) assertSame(tripwire.getStateFromMeta(meta), slots.get(32 | meta));
        assertNull(slots.get(47));
        var observer = new legacyconnector.v1_12_2.net.minecraft.block.BlockObserver();
        observer.setRegistryName("test", "observer");
        ids.clear(); slots.clear();
        BlockStateIdMap1122.mcc$addBlock(ids, slots, observer, 2);
        for (IBlockState state : observer.getBlockState().getValidStates()) {
            assertSame(state, slots.get(32 | observer.getMetaFromState(state)));
        }
        var subclass = new ObserverSubclass();
        subclass.setRegistryName("test", "observer_subclass");
        ids.clear(); slots.clear();
        BlockStateIdMap1122.mcc$addBlock(ids, slots, subclass, 2);
        for (IBlockState state : subclass.getBlockState().getValidStates()) {
            int meta = subclass.getMetaFromState(state);
            assertSame(subclass.getStateFromMeta(meta), slots.get(32 | meta));
        }
    }

}
