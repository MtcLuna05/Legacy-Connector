package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.event.EventHooks;

/** Furnace fuel lookup before or after a translated item's modern registry holder is bound. */
public final class FuelLookup1122 {
    private static final java.util.Set<Class<?>> REPORTED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private FuelLookup1122() {}

    public static int burnTime(ItemStack stack) { return burnTime(stack, null); }

    /** The synthesizer already called the item's override; do not invoke it a second time. */
    public static int burnTimeAfterOwn(ItemStack stack, int own) { return own >= 0 ? own : burnTime(stack, own); }

    private static int burnTime(ItemStack stack, Integer knownOwn) {
        if (stack == null || stack.isEmpty()) return 0;
        net.minecraft.world.item.ItemStack modern;
        try { modern = Stacks1122.toModern(stack); }
        catch (ThreadDeath | VirtualMachineError fatal) { throw fatal; } catch (Throwable failure) { report(stack, failure); return legacyFallback(stack, null, knownOwn); }
        if (!modern.isEmpty() && modern.getItem().builtInRegistryHolder().isBound()) {
            try { return Math.max(0, modern.getBurnTime(RecipeType.SMELTING)); }
            catch (ThreadDeath | VirtualMachineError fatal) { throw fatal; } catch (Throwable failure) { report(stack, failure); return 0; }
        }
        return legacyFallback(stack, modern, knownOwn);
    }

    private static int legacyFallback(ItemStack stack, net.minecraft.world.item.ItemStack modern, Integer knownOwn) {
        int burn = knownOwn == null ? -1 : knownOwn;
        if (knownOwn == null) {
            try { burn = stack.getItem().getItemBurnTime(stack); }
            catch (ThreadDeath | VirtualMachineError fatal) { throw fatal; } catch (Throwable failure) { report(stack, failure); }
        }
        if (modern != null && !modern.isEmpty()) {
            try { burn = EventHooks.getItemBurnTime(modern, burn, RecipeType.SMELTING); }
            catch (ThreadDeath | VirtualMachineError fatal) { throw fatal; } catch (Throwable failure) { report(stack, failure); }
        } else {
            try {
                var event = new legacyconnector.v1_12_2.net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent(stack, burn);
                legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
                burn = event.getBurnTime();
            } catch (ThreadDeath | VirtualMachineError fatal) { throw fatal; } catch (Throwable failure) { report(stack, failure); }
        }
        if (burn >= 0) return burn;
        try { return Math.max(0, GameRegistry.getFuelValue(stack)); }
        catch (ThreadDeath | VirtualMachineError fatal) { throw fatal; } catch (Throwable failure) { report(stack, failure); return 0; }
    }

    private static void report(ItemStack stack, Throwable failure) {
        var type = stack.getItem().getClass();
        if (REPORTED.add(type)) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Fuel")
                .warn("Fuel lookup for {} failed; the legacy fallback is used where possible: {}", type.getName(), failure.toString());
    }
}
