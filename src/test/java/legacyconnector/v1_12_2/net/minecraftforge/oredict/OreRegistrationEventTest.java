package legacyconnector.v1_12_2.net.minecraftforge.oredict;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OreRegistrationEventTest {
    private static final String NAME = "testLateOreRemoval";

    public static final class RemovalListener {
        ItemStack seen;
        boolean removed;

        @SubscribeEvent
        public void onOre(OreDictionary.OreRegisterEvent event) {
            if (!NAME.equals(event.getName())) return;
            seen = event.getOre();
            removed = OreDictionary.getOres(NAME).remove(event.getOre());
        }
    }

    @Test
    void eventProvidesStoredCopyThatListenerCanRemove() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(),
                java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ItemStack input = new ItemStack(new Item(), 1, 4);
        RemovalListener listener = new RemovalListener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            OreDictionary.registerOre(NAME, input);
            assertNotNull(listener.seen);
            assertTrue(listener.removed);
            assertNotSame(input, listener.seen);
            assertTrue(OreDictionary.getOres(Integer.valueOf(OreDictionary.getOreID(NAME))).isEmpty());
            assertEquals(0, OreDictionary.getOreIDs(input).length);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }
}
