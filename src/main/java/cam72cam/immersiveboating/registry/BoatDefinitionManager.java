package cam72cam.immersiveboating.registry;

import cam72cam.immersiveboating.ImmersiveBoating;
import cam72cam.mod.resource.Identifier;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public final class BoatDefinitionManager {
    public static final String DEFAULT_BOAT = "wooden_boat";
    private static final Map<String, BoatDefinition> DEFINITIONS = new LinkedHashMap<>();

    private BoatDefinitionManager() {
    }

    public static void reload() {
        DEFINITIONS.clear();
        Identifier index = new Identifier(ImmersiveBoating.MODID, "boats/boats.json");
        try {
            for (InputStream stream : index.getResourceStreamAll()) {
                loadIndex(stream);
            }
        } catch (Exception ex) {
            ImmersiveBoating.catching(ex, "Unable to load boat definition index");
        }

        if (DEFINITIONS.isEmpty()) {
            ImmersiveBoating.warn("No boat definitions were loaded; Immersive Boating will not have spawnable boats.");
        }
    }

    public static BoatDefinition get(String id) {
        BoatDefinition definition = DEFINITIONS.get(id);
        if (definition != null) {
            return definition;
        }
        return getDefault();
    }

    public static BoatDefinition getDefault() {
        BoatDefinition definition = DEFINITIONS.get(DEFAULT_BOAT);
        if (definition != null) {
            return definition;
        }
        return DEFINITIONS.values().stream().findFirst().orElse(null);
    }

    public static Collection<BoatDefinition> all() {
        return DEFINITIONS.values();
    }

    private static void loadIndex(InputStream stream) throws Exception {
        JsonObject json = parseJsonObject(stream);
        JsonArray boats = json.getAsJsonArray("boats");
        if (boats == null) {
            return;
        }
        for (JsonElement entry : boats) {
            if (!entry.isJsonPrimitive()) {
                continue;
            }
            loadDefinition(entry.getAsString());
        }
    }

    private static void loadDefinition(String rawId) {
        String id = normalizeId(rawId);
        Identifier resource = definitionResource(rawId);
        try (InputStream stream = resource.getResourceStream()) {
            JsonObject json = parseJsonObject(stream);
            BoatDefinition definition = new BoatDefinition(id, json);
            DEFINITIONS.put(definition.id(), definition);
            ImmersiveBoating.info("Loaded boat definition %s (%s)", definition.id(), definition.name());
        } catch (Exception ex) {
            ImmersiveBoating.catching(ex, "Unable to load boat definition %s", rawId);
        }
    }

    @SuppressWarnings("deprecation")
    private static JsonObject parseJsonObject(InputStream stream) throws Exception {
        try (InputStreamReader reader = new InputStreamReader(stream)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }

    private static String normalizeId(String rawId) {
        String value = rawId;
        if (value.contains(":")) {
            value = value.substring(value.indexOf(':') + 1);
        }
        if (value.startsWith("boats/")) {
            value = value.substring("boats/".length());
        }
        if (value.endsWith(".json")) {
            value = value.substring(0, value.length() - ".json".length());
        }
        return value;
    }

    private static Identifier definitionResource(String rawId) {
        if (rawId.contains(":")) {
            Identifier identifier = new Identifier(rawId);
            String path = identifier.getPath();
            if (!path.endsWith(".json")) {
                path = path + ".json";
            }
            return new Identifier(identifier.getDomain(), path);
        }

        String path = rawId;
        if (!path.startsWith("boats/")) {
            path = "boats/" + path;
        }
        if (!path.endsWith(".json")) {
            path = path + ".json";
        }
        return new Identifier(ImmersiveBoating.MODID, path);
    }
}
