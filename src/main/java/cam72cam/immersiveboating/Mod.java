package cam72cam.immersiveboating;

import cam72cam.mod.ModCore;

@net.minecraftforge.fml.common.Mod(modid = Mod.MODID, name = "Immersive Boating", version = "0.1.0", dependencies = "required-after:universalmodcore@[1.2, 1.3)", acceptedMinecraftVersions = "[1.12,1.13)")
public class Mod {
    public static final String MODID = "immersiveboating";

    static {
        try {
            ModCore.register(new cam72cam.immersiveboating.ImmersiveBoating());
        } catch (Exception e) {
            throw new RuntimeException("Could not load mod " + MODID, e);
        }
    }
}
