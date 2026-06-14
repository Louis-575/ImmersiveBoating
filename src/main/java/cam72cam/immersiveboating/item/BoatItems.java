package cam72cam.immersiveboating.item;

import cam72cam.mod.item.CreativeTab;
import cam72cam.mod.item.ItemStack;

public final class BoatItems {
    public static final CreativeTab TAB = new CreativeTab("immersiveboating", BoatItems::tabIcon);
    public static final ItemBoat NARROWBOAT = new ItemBoat();

    private BoatItems() {
    }

    public static void register() {
        // Loads static item constructors.
    }

    private static ItemStack tabIcon() {
        return new ItemStack(NARROWBOAT, 1);
    }
}
