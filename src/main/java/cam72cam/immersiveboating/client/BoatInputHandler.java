package cam72cam.immersiveboating.client;

import cam72cam.immersiveboating.entity.BoatEntity;
import cam72cam.immersiveboating.net.BoatControlPacket;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.event.ClientEvents;
import net.minecraft.client.Minecraft;

public final class BoatInputHandler {
    private BoatInputHandler() {
    }

    public static void register() {
        ClientEvents.TICK.subscribe(BoatInputHandler::tick);
    }

    private static void tick() {
        if (!MinecraftClient.isReady()) {
            return;
        }

        Entity riding = MinecraftClient.getPlayer().getRiding();
        if (!(riding instanceof BoatEntity)) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        double throttleInput = axis(minecraft.gameSettings.keyBindForward.isKeyDown(), minecraft.gameSettings.keyBindBack.isKeyDown());
        double rudderInput = axis(minecraft.gameSettings.keyBindRight.isKeyDown(), minecraft.gameSettings.keyBindLeft.isKeyDown());
        new BoatControlPacket((BoatEntity) riding, throttleInput, rudderInput).sendToServer();
    }

    private static double axis(boolean positive, boolean negative) {
        if (positive == negative) {
            return 0;
        }
        return positive ? 1 : -1;
    }
}
