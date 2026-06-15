package cam72cam.immersiveboating.item;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.block.BoatBlocks;
import cam72cam.immersiveboating.entity.Boat;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.item.CreativeTab;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.serialization.TagField;
import cam72cam.mod.text.PlayerMessage;
import cam72cam.mod.util.Facing;
import cam72cam.mod.world.World;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class ItemMooringRope extends CustomItem {
    public ItemMooringRope() {
        super(ImmersiveBoating.MODID, "mooring_rope");
    }

    @Override
    public List<CreativeTab> getCreativeTabs() {
        return Collections.singletonList(BoatItems.TAB);
    }

    @Override
    public int getStackSize() {
        return 16;
    }

    @Override
    public List<String> getTooltip(ItemStack itemStack) {
        return Arrays.asList(
                "Click a boat or mooring post,",
                "then click another boat or post to tie them."
        );
    }

    @Override
    public ClickResult onClickBlock(Player player, World world, Vec3i pos, Player.Hand hand, Facing facing, Vec3d inBlockPos) {
        if (!world.isBlock(pos, BoatBlocks.MOORING_POST)) {
            return ClickResult.PASS;
        }

        if (world.isClient) {
            return ClickResult.ACCEPTED;
        }

        ItemStack stack = player.getHeldItem(hand);
        Data data = new Data(stack);
        if (player.isCrouching()) {
            data.clear();
            data.write();
            player.sendMessage(PlayerMessage.direct("Cleared mooring rope selection."));
            return ClickResult.ACCEPTED;
        }

        if (data.boatId != null) {
            Boat boat = world.getEntity(data.boatId, Boat.class);
            if (boat != null) {
                boat.tieToPost(pos);
                player.sendMessage(PlayerMessage.direct("Tied boat to mooring post."));
            } else {
                player.sendMessage(PlayerMessage.direct("That boat is no longer loaded."));
            }
            data.clear();
            data.write();
            return ClickResult.ACCEPTED;
        }

        data.postPos = pos;
        data.write();
        player.sendMessage(PlayerMessage.direct("Selected mooring post."));
        return ClickResult.ACCEPTED;
    }

    public static boolean onClickBoat(Boat boat, Player player, Player.Hand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack == null || !stack.is(BoatItems.MOORING_ROPE)) {
            return false;
        }

        if (boat.getWorld().isClient) {
            return true;
        }

        Data data = new Data(stack);
        if (player.isCrouching()) {
            boat.clearMooringLink();
            data.clear();
            data.write();
            player.sendMessage(PlayerMessage.direct("Untied boat."));
            return true;
        }

        if (data.postPos != null) {
            if (boat.getWorld().isBlock(data.postPos, BoatBlocks.MOORING_POST)) {
                boat.tieToPost(data.postPos);
                player.sendMessage(PlayerMessage.direct("Tied boat to mooring post."));
            } else {
                player.sendMessage(PlayerMessage.direct("That mooring post is gone."));
            }
            data.clear();
            data.write();
            return true;
        }

        if (data.boatId != null) {
            Boat other = boat.getWorld().getEntity(data.boatId, Boat.class);
            if (other != null && !other.getUUID().equals(boat.getUUID())) {
                boat.tieToBoat(other);
                other.tieToBoat(boat);
                data.clear();
                data.write();
                player.sendMessage(PlayerMessage.direct("Tied boats together."));
            } else {
                player.sendMessage(PlayerMessage.direct("Selected boat."));
                data.boatId = boat.getUUID();
                data.write();
            }
            return true;
        }

        data.boatId = boat.getUUID();
        data.write();
        player.sendMessage(PlayerMessage.direct("Selected boat."));
        return true;
    }

    public static class Data extends ItemDataSerializer {
        @TagField("boat")
        public UUID boatId;

        @TagField("post")
        public Vec3i postPos;

        public Data(ItemStack stack) {
            super(stack);
        }

        private void clear() {
            boatId = null;
            postPos = null;
        }
    }
}
