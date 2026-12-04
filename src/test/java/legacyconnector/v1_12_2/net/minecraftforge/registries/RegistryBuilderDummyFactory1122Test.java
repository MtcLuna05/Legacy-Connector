package legacyconnector.v1_12_2.net.minecraftforge.registries;

import java.util.concurrent.atomic.AtomicReference;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegistryBuilderDummyFactory1122Test {
    private static class Entry extends IForgeRegistryEntry.Impl<Entry> {}

    @Test void forgeRegistryDeclaresLegacyMixinShadowMethods() throws Exception {
        // Mixins target ForgeRegistry itself, while the implementation lives in Reg.
        assertEquals(void.class, ForgeRegistry.class.getDeclaredMethod("register", IForgeRegistryEntry.class).getReturnType());
        assertEquals(IForgeRegistryEntry.class, ForgeRegistry.class.getDeclaredMethod("remove", ResourceLocation.class).getReturnType());
        assertEquals(void.class, ForgeRegistry.class.getDeclaredMethod("unfreeze").getReturnType());
        assertEquals(IForgeRegistryEntry.class, ForgeRegistry.class.getDeclaredMethod("getValue", int.class).getReturnType());
        assertEquals(int.class, ForgeRegistry.class.getDeclaredMethod("add", int.class, IForgeRegistryEntry.class, String.class).getReturnType());
    }

    @Test void exposesConfiguredFactoryBeforeCreateCallback() throws Exception {
        var expected = new Entry().setRegistryName(new ResourceLocation("test:missing"));
        IForgeRegistry.DummyFactory<Entry> factory = name -> expected;
        AtomicReference<Object> duringCreate = new AtomicReference<>();
        var field = ForgeRegistry.class.getDeclaredField("dummyFactory");
        field.setAccessible(true);
        var builder = new RegistryBuilder<Entry>()
                .setName(new ResourceLocation("test:factory_reg"))
                .setType(Entry.class)
                .set(factory)
                .add((IForgeRegistry.CreateCallback<Entry>) (registry, stage) -> {
                    try { duringCreate.set(field.get(registry)); }
                    catch (IllegalAccessException e) { throw new AssertionError(e); }
                });
        var created = builder.create();
        assertSame(factory, duringCreate.get());
        assertSame(factory, field.get(created));
        assertSame(expected, factory.createDummy(new ResourceLocation("test:missing")));
    }
}
