package cam72cam.immersiveboating.render;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.item.ItemBoat;
import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.model.obj.OBJModel;
import cam72cam.mod.render.ItemRender;
import cam72cam.mod.render.StandardModel;
import cam72cam.mod.render.obj.OBJRender;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.world.World;

import java.util.HashMap;
import java.util.Map;

public class BoatItemModel implements ItemRender.ISpriteItemModel {
    private static final Map<String, OBJModel> MODELS = new HashMap<>();

    @Override
    public StandardModel getModel(World world, ItemStack stack) {
        return new StandardModel().addCustom((state, partialTicks) -> renderBoat(stack, state, false));
    }

    @Override
    public Identifier getSpriteKey(ItemStack stack) {
        BoatDefinition definition = ItemBoat.definitionFor(stack);
        String id = definition == null ? "missing" : definition.id();
        return new Identifier(ImmersiveBoating.MODID, "items/" + id + "_preview_v3");
    }

    @Override
    public StandardModel getSpriteModel(ItemStack stack) {
        return new StandardModel().addCustom((state, partialTicks) -> renderBoat(stack, state, true));
    }

    public static void clearCache() {
        for (OBJModel model : MODELS.values()) {
            model.free();
        }
        MODELS.clear();
    }

    private static void renderBoat(ItemStack stack, RenderState state, boolean sprite) {
        BoatDefinition definition = ItemBoat.definitionFor(stack);
        if (definition == null) {
            return;
        }

        OBJModel model = model(definition);
        if (model == null) {
            return;
        }

        state.cull_face(false);
        if (sprite) {
            applySpriteTransform(state, definition);
        } else {
            applyItemTransform(state, definition);
        }
        applyModelAxisTransform(state, definition);

        OBJModel.Binder binder = model.binder();
        if (sprite) {
            binder.synchronous();
        }

        try (OBJRender.Binding binding = sprite ? binder.bind(state, true) : binder.bind(state)) {
            binding.draw(model.groups());
        }
    }

    private static void applyItemTransform(RenderState state, BoatDefinition definition) {
        double largest = Math.max(definition.lengthMeters(), Math.max(definition.widthMeters(), definition.heightMeters()));
        double scale = 0.85 / Math.max(1.0, largest);
        state.translate(0.5, 0.35, 0.5)
                .rotate(25, 1, 0, 0)
                .rotate(45, 0, 1, 0)
                .scale(scale, scale, scale);
    }

    private static void applySpriteTransform(RenderState state, BoatDefinition definition) {
        double sideSize = Math.max(definition.heightMeters(), definition.widthMeters());
        double scale = 1.6 / Math.max(0.5, sideSize);
        double lengthScale = scale / Math.max(1.0, definition.lengthMeters() / 2.0);
        state.translate(0, 0.85, -0.5)
                .scale(scale, scale, lengthScale)
                .rotate(85, 0, 1, 0);
    }

    private static void applyModelAxisTransform(RenderState state, BoatDefinition definition) {
        if ("z".equalsIgnoreCase(definition.modelUpAxis())) {
            state.rotate(-90, 1, 0, 0);
        }
    }

    private static OBJModel model(BoatDefinition definition) {
        if (MODELS.containsKey(definition.id())) {
            return MODELS.get(definition.id());
        }

        try {
            OBJModel model = new OBJModel(definition.model(), 0.0f, definition.modelScale());
            MODELS.put(definition.id(), model);
            return model;
        } catch (Exception ex) {
            ImmersiveBoating.catching(ex, "Unable to load boat item OBJ model %s", definition.model());
            MODELS.put(definition.id(), null);
            return null;
        }
    }
}
