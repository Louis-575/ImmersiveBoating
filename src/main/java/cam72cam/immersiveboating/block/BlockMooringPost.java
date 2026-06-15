package cam72cam.immersiveboating.block;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.item.BoatItems;
import cam72cam.mod.block.BlockType;
import cam72cam.mod.block.Material;
import cam72cam.mod.entity.Player;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.util.Facing;
import cam72cam.mod.world.World;

public class BlockMooringPost extends BlockType {
    public BlockMooringPost() {
        super(ImmersiveBoating.MODID, "mooring_post");
    }

    @Override
    public boolean tryBreak(World world, Vec3i pos, Player player) {
        return true;
    }

    @Override
    public Material getMaterial() {
        return Material.WOOD;
    }

    @Override
    public float getHardness() {
        return 1.2f;
    }

    @Override
    public float getExplosionResistance() {
        return 6.0f;
    }

    @Override
    public void onBreak(World world, Vec3i pos) {
    }

    @Override
    public boolean onClick(World world, Vec3i pos, Player player, Player.Hand hand, Facing facing, Vec3d hit) {
        return false;
    }

    @Override
    public ItemStack onPick(World world, Vec3i pos) {
        return new ItemStack(BoatItems.MOORING_POST, 1);
    }

    @Override
    public void onNeighborChange(World world, Vec3i pos, Vec3i neighbor) {
    }

    @Override
    public IBoundingBox getBoundingBox(World world, Vec3i pos) {
        return IBoundingBox.from(new Vec3d(0.375, 0, 0.375), new Vec3d(0.625, 1.0, 0.625)).offset(new Vec3d(pos));
    }
}
