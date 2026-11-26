package legacyconnector.v1_12_2.net.minecraft.block;

/** Forge 1.12 stores each state's tool and level independently in metadata slots. */
final class HarvestLevels {
    final String[] tools = new String[16];
    final int[] levels = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1};

    void set(int meta, String tool, int level) { tools[meta] = tool; levels[meta] = level; }
    String tool(int meta) { return tools[meta]; }
    int level(int meta) { return levels[meta]; }
}
