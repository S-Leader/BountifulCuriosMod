package keletu.bountifulcurios;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server settings (serverconfig/bountifulcurios-server.toml in the world folder, sent to players when they join). */
public final class ModConfig {
    public static final ForgeConfigSpec SPEC;
    /** Same option and default as Bountiful Baubles for 1.12.2. */
    public static final ForgeConfigSpec.BooleanValue INTERDIMENSIONAL_RECALL;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        INTERDIMENSIONAL_RECALL = builder
                .comment("Can magic/wormhole mirrors and recall potions recall interdimensionally?")
                .define("interdimensionalRecall", false);
        SPEC = builder.build();
    }

    private ModConfig() {
    }
}
