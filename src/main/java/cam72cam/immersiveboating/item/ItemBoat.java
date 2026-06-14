package cam72cam.immersiveboating.item;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.entity.Boat;
import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.immersiveboating.registry.BoatDefinitionManager;
import cam72cam.immersiveboating.util.BoatWaterUtil;
import cam72cam.mod.entity.EntityRegistry;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ItemBoat extends CustomItem {
    public ItemBoat() {
        super(ImmersiveBoating.MODID, "boat");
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
    public List<ItemStack> getItemVariants(CreativeTab creativeTab) {
        if (creativeTab != null && !creativeTab.equals(BoatItems.TAB)) {
            return Collections.emptyList();
        }

        List<ItemStack> items = new ArrayList<>();
        for (BoatDefinition definition : BoatDefinitionManager.all()) {
            ItemStack stack = stackFor(definition);
            items.add(stack);
        }

        if (items.isEmpty()) {
            items.add(new ItemStack(this, 1));
        }
        return items;
    }

    @Override
    public String getCustomName(ItemStack stack) {
        BoatDefinition definition = definitionFor(stack);
        return definition == null ? null : definition.name();
    }

    @Override
    public List<String> getTooltip(ItemStack itemStack) {
        BoatDefinition definition = definitionFor(itemStack);
        if (definition == null) {
            return Collections.singletonList("No boat definitions loaded");
        }
        return java.util.Arrays.asList(
                definition.name(),
                String.format("%.1fm x %.1fm, %.0f kg", definition.lengthMeters(), definition.widthMeters(), definition.weightKg()),
                String.format("%s, %.0f hp, %dL fuel", definition.powerType(), definition.horsepower(), definition.fuelCapacityLitres()),
                String.format("%d cargo slots, %.0f kg cargo", definition.cargoSlots(), definition.cargoCapacityKg())
        );
    }

    @Override
    public ClickResult onClickBlock(Player player, World world, Vec3i pos, Player.Hand hand, Facing facing, Vec3d inBlockPos) {
        BoatDefinition definition = definitionFor(player.getHeldItem(hand));
        if (definition == null) {
            if (world.isServer) {
                player.sendMessage(PlayerMessage.direct("No boat definitions are loaded."));
            }
            return ClickResult.REJECTED;
        }

        if (world.isClient) {
            return ClickResult.ACCEPTED;
        }

        Vec3i target = BoatWaterUtil.isWater(world, pos) ? pos : pos.offset(facing);
        Vec3d spawn = new Vec3d(target.x + 0.5, target.y + 1.0 - definition.draftMeters(), target.z + 0.5);
        Double surface = BoatWaterUtil.findWaterSurface(world, spawn);
        if (surface != null) {
            spawn = new Vec3d(spawn.x, surface - definition.draftMeters(), spawn.z);
        }

        Boat boat = (Boat) EntityRegistry.create(world, Boat.class);
        boat.setDefinition(definition);
        boat.setPosition(spawn);
        boat.setRotationYaw(player.getRotationYaw());
        world.spawnEntity(boat);

        if (!player.isCreative()) {
            player.getHeldItem(hand).shrink(1);
        }

        return ClickResult.ACCEPTED;
    }

    public static ItemStack stackFor(BoatDefinition definition) {
        ItemStack stack = new ItemStack(BoatItems.BOAT, 1);
        Data data = new Data(stack);
        data.definitionId = definition.id();
        data.write();
        return stack;
    }

    public static BoatDefinition definitionFor(ItemStack stack) {
        Data data = new Data(stack);
        if (data.definitionId != null && !data.definitionId.isEmpty()) {
            return BoatDefinitionManager.get(data.definitionId);
        }
        return BoatDefinitionManager.getDefault();
    }

    public static class Data extends ItemDataSerializer {
        @TagField("definition")
        public String definitionId;

        public Data(ItemStack stack) {
            super(stack);
        }
    }
}
