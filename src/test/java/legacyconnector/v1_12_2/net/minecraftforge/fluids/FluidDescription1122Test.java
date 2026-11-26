package legacyconnector.v1_12_2.net.minecraftforge.fluids;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidType;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.FluidBridge1122;

class FluidDescription1122Test {
    @Test void generatedTypeCannotBeItsOwnFallbackButNativeDescriptionsStillWork() throws Exception {
        var legacy = new Fluid("missing_fluid_description_fixture", null, null);
        var constructor = Class.forName(FluidBridge1122.class.getName() + "$LegacyFluidType").getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        var generated = (FluidType) constructor.newInstance(legacy.getName(), legacy);
        assertNull(Fluid.mcc$modernName(generated));
        var nativeType = new FluidType(FluidType.Properties.create()) {
            @Override public Component getDescription() { return Component.literal("Native name"); }
        };
        assertEquals("Native name", Fluid.mcc$modernName(nativeType));
    }
}
