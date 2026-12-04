package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.GameData;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RegistryWrapperAndFuel1122Test {
    private static net.minecraft.world.item.Item unbound;

    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true); dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        // Construct the exact orphan shape without leaking an unregistered entry into the shared registry.
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var pending = net.minecraft.core.MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        var frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
        pending.setAccessible(true); frozen.setAccessible(true);
        synchronized (registry) {
            var previousPending = pending.get(registry); boolean wasFrozen = frozen.getBoolean(registry);
            try {
                if (previousPending == null) pending.set(registry, new java.util.IdentityHashMap<>());
                frozen.setBoolean(registry, false);
                unbound = new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties());
                ((java.util.Map<?, ?>) pending.get(registry)).remove(unbound);
            } finally { pending.set(registry, previousPending); frozen.setBoolean(registry, wasFrozen); }
        }
    }

    static class TestEntry extends IForgeRegistryEntry.Impl<TestEntry> {}
    static class Unknown extends IForgeRegistryEntry.Impl<Unknown> {}

    @Test void wrapperIsStableLiveAndUsesTheRealForgeRegistry() {
        var registry = Registries1122.custom(new ResourceLocation("test:wrapper"), TestEntry.class);
        var wrapper = GameData.getWrapper(TestEntry.class);
        assertSame(wrapper, GameData.getWrapper(TestEntry.class));
        assertFalse(wrapper.iterator().hasNext());
        var first = new TestEntry(); var firstId = new ResourceLocation("test:first");
        wrapper.putObject(firstId, first);
        assertSame(first, registry.getValue(firstId));
        assertSame(first, wrapper.getObject(firstId));
        assertSame(first, wrapper.iterator().next());
        assertEquals(firstId, wrapper.getNameForObject(first));
        assertEquals(0, wrapper.getIDForObject(first));
        assertSame(first, wrapper.getObjectById(0));
        assertTrue(wrapper.containsKey(firstId));
        assertNull(wrapper.getObject(new ResourceLocation("test:missing")));
        registry.remove(firstId);
        assertFalse(wrapper.iterator().hasNext());
        ((legacyconnector.v1_12_2.net.minecraftforge.registries.ILockableRegistry) wrapper).lock();
        assertThrows(IllegalStateException.class, () -> wrapper.putObject(new ResourceLocation("test:locked"), new TestEntry()));
        assertThrows(NullPointerException.class, () -> GameData.getWrapper(Unknown.class));
        assertSame(Registries1122.DATA_SERIALIZERS, legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.findRegistry(
                legacyconnector.v1_12_2.net.minecraftforge.registries.DataSerializerEntry.class));
    }

    @Test void villagerWrapperIncludesVanillaCareersForTheJERIterationPath() {
        var wrapper = GameData.getWrapper(legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession.class);
        var entries = new java.util.ArrayList<legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession>();
        wrapper.forEach(entries::add);
        assertTrue(entries.size() >= 6);
        var farmer = wrapper.getObject(new ResourceLocation("minecraft:farmer"));
        assertNotNull(farmer);
        assertFalse(farmer.mcc$careers().isEmpty());
        assertEquals("farmer", farmer.mcc$careers().getFirst().getName());
        assertSame(farmer.mcc$careers(), legacyconnector.v1_12_2.net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(
                legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession.class, farmer, "careers"));
        var career = farmer.mcc$careers().getFirst();
        assertNotNull(legacyconnector.v1_12_2.net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer.class, career, "trades"));
        assertEquals(career.getId(), ((Integer) legacyconnector.v1_12_2.net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer.class, career, "id")).intValue());
    }

    static class LegacyFuel extends legacyconnector.v1_12_2.net.minecraft.item.Item implements ItemBridge1122.NativeItemWithVariants {
        final int burn;
        LegacyFuel(int burn) { this.burn = burn; }
        @Override public int getItemBurnTime(ItemStack stack) { return burn; }
        @Override public net.minecraft.world.item.Item nativeVariant(int meta) { return unbound; }
    }

    @Test void orphanFuelHolderUsesLegacyCallbacksWithoutAccessingTheUnboundKey() {
        assertFalse(unbound.builtInRegistryHolder().isBound());
        assertThrows(IllegalStateException.class, () -> new net.minecraft.world.item.ItemStack(unbound).getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING));
        var ownFuel = new LegacyFuel(420);
        assertEquals(420, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(ownFuel)));
        var handlerFuel = new LegacyFuel(-1);
        legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry.registerFuelHandler(stack -> stack.getItem() == handlerFuel ? 240 : 0);
        assertEquals(240, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(handlerFuel)));
        assertEquals(0, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(new LegacyFuel(-1))));
        var broken = new LegacyFuel(-1) { @Override public int getItemBurnTime(ItemStack stack) { throw new AssertionError("broken fuel callback"); } };
        assertEquals(0, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(broken)));
    }

    static class FuelEventListener {
        final LegacyFuel item;
        FuelEventListener(LegacyFuel item) { this.item = item; }
        @legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void onFuel(legacyconnector.v1_12_2.net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent event) {
            if (event.getItemStack().getItem() == item) event.setBurnTime(135);
        }
    }

    @Test void noModernItemStillDispatchesLegacyFuelEvent() {
        var noModern = new LegacyFuel(-1) { @Override public net.minecraft.world.item.Item nativeVariant(int meta) { return null; } };
        var listener = new FuelEventListener(noModern);
        var bus = legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.register(listener);
        try { assertEquals(135, legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(noModern))); }
        finally { bus.unregister(listener); }
    }
}
