package cc.fascinated.fascinatedutils.systems.config.impl.config;

import cc.fascinated.fascinatedutils.systems.config.ConfigVersion;
import cc.fascinated.fascinatedutils.systems.config.io.GsonSerializable;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.UUID;

@ConfigVersion(1)
public record FascinatedConfig(UUID activeProfileId,
                               JsonObject globalSettings) implements GsonSerializable<FascinatedConfig> {

    public static FascinatedConfig defaults() {
        return new FascinatedConfig(null, new JsonObject());
    }

    @Override
    public JsonElement serialize(Gson gson) {
        JsonObject root = new JsonObject();
        // A JSON null tells the save merge to remove the stored id, so a cleared active profile is not restored from disk.
        root.add("active_profile_id", activeProfileId != null ? new JsonPrimitive(activeProfileId.toString()) : JsonNull.INSTANCE);
        root.add("settings", globalSettings != null ? globalSettings : new JsonObject());
        return root;
    }

    @Override
    public FascinatedConfig deserialize(JsonElement data, Gson gson) {
        JsonObject root = data.getAsJsonObject();
        UUID deserializedActiveProfileId = null;
        if (root.has("active_profile_id")) {
            try {
                deserializedActiveProfileId = UUID.fromString(root.get("active_profile_id").getAsString());
            } catch (RuntimeException ignored) {
                // Wrong JSON type or malformed UUID: fall back to no active profile.
            }
        }
        JsonElement settingsElement = root.get("settings");
        JsonObject deserializedGlobalSettings = settingsElement != null && settingsElement.isJsonObject() ? settingsElement.getAsJsonObject() : new JsonObject();
        return new FascinatedConfig(deserializedActiveProfileId, deserializedGlobalSettings);
    }
}
