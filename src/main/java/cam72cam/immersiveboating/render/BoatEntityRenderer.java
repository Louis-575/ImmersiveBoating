package cam72cam.immersiveboating.render;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.entity.BoatEntity;
import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.mod.model.obj.OBJModel;
import cam72cam.mod.render.IEntityRender;
import cam72cam.mod.render.obj.OBJRender;
import cam72cam.mod.render.opengl.RenderState;

import java.util.HashMap;
import java.util.Map;

public class BoatEntityRenderer implements IEntityRender<BoatEntity> {
    private static final Map<String, OBJModel> MODELS = new HashMap<>();

    @Override
    public void render(BoatEntity entity, RenderState state, float partialTicks) {
        BoatDefinition definition = entity.getDefinition();
        if (definition == null) {
            return;
        }

        OBJModel model = model(definition);
        if (model == null) {
            return;
        }

        RenderState modelState = state.clone();
        if ("z".equalsIgnoreCase(definition.modelUpAxis())) {
            modelState.rotate(-90, 1, 0, 0);
        }

        try (OBJRender.Binding binding = model.binder().bind(modelState)) {
            binding.draw(model.groups());
        }
    }

    @Override
    public void postRender(BoatEntity entity, RenderState state, float partialTicks) {
    }

    public static void clearCache() {
        for (OBJModel model : MODELS.values()) {
            model.free();
        }
        MODELS.clear();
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
            ImmersiveBoating.catching(ex, "Unable to load boat OBJ model %s", definition.model());
            MODELS.put(definition.id(), null);
            return null;
        }
    }
}
