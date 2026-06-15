package cam72cam.immersiveboating;

import cam72cam.immersiveboating.client.BoatInputHandler;
import cam72cam.immersiveboating.block.BoatBlocks;
import cam72cam.immersiveboating.entity.Boat;
import cam72cam.immersiveboating.item.BoatItems;
import cam72cam.immersiveboating.net.BoatControlPacket;
import cam72cam.immersiveboating.net.BoatMotionPacket;
import cam72cam.immersiveboating.registry.BoatDefinitionManager;
import cam72cam.immersiveboating.render.BoatEntityRenderer;
import cam72cam.immersiveboating.render.BoatHudOverlay;
import cam72cam.immersiveboating.render.BoatItemModel;
import cam72cam.mod.ModCore;
import cam72cam.mod.ModEvent;
import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.net.Packet;
import cam72cam.mod.net.PacketDirection;
import cam72cam.mod.render.EntityRenderer;
import cam72cam.mod.render.ItemRender;

public class ImmersiveBoating extends ModCore.Mod {
    public static final String MODID = "immersiveboating";
    public static final int ENTITY_SYNC_DISTANCE = 256;

    private static ImmersiveBoating instance;

    public ImmersiveBoating() {
        instance = this;
    }

    public static ImmersiveBoating instance() {
        return instance;
    }

    public static void catching(Throwable ex, String message, Object... params) {
        ModCore.catching(ex, message, params);
    }

    @Override
    public String modID() {
        return MODID;
    }

    @Override
    public void commonEvent(ModEvent event) {
        switch (event) {
            case CONSTRUCT:
                EntityRegistry.register(this, Boat::new, ENTITY_SYNC_DISTANCE);
                Packet.register(BoatMotionPacket::new, PacketDirection.ServerToClient);
                Packet.register(BoatControlPacket::new, PacketDirection.ClientToServer);
                BoatBlocks.register();
                BoatItems.register();
                break;
            case INITIALIZE:
                BoatDefinitionManager.reload();
                break;
            default:
                break;
        }
    }

    @Override
    public void clientEvent(ModEvent event) {
        switch (event) {
            case CONSTRUCT:
                EntityRenderer.register(Boat.class, new BoatEntityRenderer());
                BoatInputHandler.register();
                BoatHudOverlay.register();
                ItemRender.register(BoatItems.BOAT, new BoatItemModel());
                break;
            case RELOAD:
                BoatEntityRenderer.clearCache();
                BoatItemModel.clearCache();
                BoatDefinitionManager.reload();
                break;
            default:
                break;
        }
    }

    @Override
    public void serverEvent(ModEvent event) {
    }
}
