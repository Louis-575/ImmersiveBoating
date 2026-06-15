package cam72cam.immersiveboating.item;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.block.BoatBlocks;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.item.CreativeTab;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.util.Facing;
import cam72cam.mod.world.World;

import java.util.Collections;
import java.util.List;

public class ItemMooringPost extends CustomItem {
    public ItemMooringPost() {
        super(ImmersiveBoating.MODID, "mooring_post");
    }

    @Override
    public List<CreativeTab> getCreativeTabs() {
        return Collections.singletonList(BoatItems.TAB);
    }

    @Override
    public ClickResult onClickBlock(Player player, World world, Vec3i pos, Player.Hand hand, Facing facing, Vec3d inBlockPos) {
        Vec3i target = world.isReplaceable(pos) ? pos : pos.offset(facing);
        if (!world.isReplaceable(target)) {
            return ClickResult.REJECTED;
        }

        if (world.isClient) {
            return ClickResult.ACCEPTED;
        }

        world.setBlock(target, BoatBlocks.MOORING_POST);
        if (!player.isCreative()) {
            player.getHeldItem(hand).shrink(1);
        }
        return ClickResult.ACCEPTED;
    }
}
