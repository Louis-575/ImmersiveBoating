package cam72cam.immersiveboating.item;

import cam72cam.mod.item.CreativeTab;
import cam72cam.mod.item.ItemStack;

public final class BoatItems {
    public static final CreativeTab TAB = new CreativeTab("immersiveboating", BoatItems::tabIcon);
    public static final ItemBoat BOAT = new ItemBoat();
    public static final ItemMooringRope MOORING_ROPE = new ItemMooringRope();
    public static final ItemMooringPost MOORING_POST = new ItemMooringPost();

    private BoatItems() {
    }

    public static void register() {
        // Loads static item constructors.
    }

    private static ItemStack tabIcon() {
        cam72cam.immersiveboating.registry.BoatDefinition definition = cam72cam.immersiveboating.registry.BoatDefinitionManager.getDefault();
        return definition == null ? new ItemStack(BOAT, 1) : ItemBoat.stackFor(definition);
    }
}
