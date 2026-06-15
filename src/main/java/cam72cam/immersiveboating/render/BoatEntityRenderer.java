package cam72cam.immersiveboating.render;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.immersiveboating.entity.Boat;
import cam72cam.immersiveboating.registry.BoatDefinition;
import cam72cam.mod.model.obj.OBJModel;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.IEntityRender;
import cam72cam.mod.render.obj.OBJRender;
import cam72cam.mod.render.opengl.RenderState;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

public class BoatEntityRenderer implements IEntityRender<Boat> {
    private static final Map<String, OBJModel> MODELS = new HashMap<>();

    @Override
    public void render(Boat entity, RenderState state, float partialTicks) {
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
    public void postRender(Boat entity, RenderState state, float partialTicks) {
        Vec3d target = entity.getMooringTargetPosition();
        if (target == null) {
            return;
        }

        Vec3d end = target.subtract(entity.getPosition());
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glLineWidth(2.0f);
        GL11.glColor4d(0.36, 0.22, 0.11, 1.0);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex3d(0, 0.25, 0);
        GL11.glVertex3d(end.x, end.y, end.z);
        GL11.glEnd();
        GL11.glPopAttrib();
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
