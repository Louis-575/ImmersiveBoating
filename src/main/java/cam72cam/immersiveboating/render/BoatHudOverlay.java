package cam72cam.immersiveboating.render;

import cam72cam.immersiveboating.entity.BoatEntity;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.gui.helpers.GUIHelpers;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

public final class BoatHudOverlay {
    private BoatHudOverlay() {
    }

    public static void register() {
        ClientEvents.RENDER_OVERLAY.subscribe(BoatHudOverlay::render);
    }

    private static void render(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || !MinecraftClient.isReady()) {
            return;
        }

        Entity riding = MinecraftClient.getPlayer().getRiding();
        if (!(riding instanceof BoatEntity)) {
            return;
        }

        BoatEntity boat = (BoatEntity) riding;
        int x = 8;
        int y = GUIHelpers.getScreenHeight() - 58;
        GUIHelpers.drawRect(x - 4, y - 4, 132, 40, 0x99000000);
        GUIHelpers.drawString(String.format("Throttle: %+4.0f%%", boat.getThrottle() * 100), x, y, 0xFFFFFF);
        GUIHelpers.drawString(String.format("Rudder:   %+4.0f deg", boat.getRudderAngleDegrees()), x, y + 10, 0xFFFFFF);
        GUIHelpers.drawString(String.format("Speed:      %4.1f km/h", boat.getSpeedKph()), x, y + 20, 0xFFFFFF);
    }
}
