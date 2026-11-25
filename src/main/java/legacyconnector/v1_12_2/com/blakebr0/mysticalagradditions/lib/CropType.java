package legacyconnector.v1_12_2.com.blakebr0.mysticalagradditions.lib;

import java.util.Locale;
import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.registry.CropRegistry;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Vanilla1122;

/** The four tier-six crops supplied by the 1.12.2 addon, backed by the native crop registry. */
public class CropType {
    public enum Type implements IStringSerializable {
        NETHER_STAR, DRAGON_EGG, AWAKENED_DRACONIUM, NEUTRONIUM;

        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
        public int getTier() { return 6; }
        private Crop crop() { return CropRegistry.getInstance().getCropByName(getName()); }
        public boolean isEnabled() {
            Crop crop = crop();
            return crop != null && crop.isEnabled() && crop.getCruxBlock() != null;
        }
        public IBlockState getRoot() { return Vanilla1122.standInBlock(crop().getCruxBlock()).getDefaultState(); }
        /** Each crux has its own modern block. */
        public int getRootMeta() { return 0; }
    }
}
