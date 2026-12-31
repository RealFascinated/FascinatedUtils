package cc.fascinated.fascinatedutils.systems.hud;

import cc.fascinated.fascinatedutils.systems.hud.anchor.HUDWidgetAnchor;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

@Getter
@Setter
public class ModuleHudState {
    private float positionX = 5f;
    private float positionY = 5f;
    private float anchorOffsetX = 5f;
    private float anchorOffsetY = 5f;
    private float scale = 1.0f;
    private HUDWidgetAnchor hudAnchor = HUDWidgetAnchor.TOP_LEFT;
    /**
     * For the {@code BOTTOM} anchor only: whether the panel hangs left of the centre line (offset measured
     * from its right edge) instead of right of it (offset measured from its left edge).
     */
    private boolean bottomAnchorRightAligned = false;

    private float lastLayoutWidth = -1f;
    private float lastLayoutHeight = -1f;
    private float committedLayoutWidth = -1f;
    private float committedLayoutHeight = -1f;

    /**
     * Corners (see {@code RectCornerRoundMask}) drawn square because another HUD panel touches them.
     */
    private int squaredCornerMask;

    /**
     * Stored fields this build could not apply, keyed by JSON field. Each keeps its raw JSON, so {@link #toJson()} writes
     * it back until the field is changed.
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private final Map<String, RejectedField> rejectedFields = new HashMap<>();

    /**
     * A stored field this build could not apply.
     *
     * @param raw      the stored JSON exactly as it was read
     * @param fallback the JSON this state held for the field when the stored value was rejected
     */
    private record RejectedField(JsonElement raw, JsonElement fallback) {
    }

    /**
     * Writes this layout state to JSON for the profile file. A field that was rejected on load is written back as it was
     * stored, unless the field has since changed.
     *
     * @return the serialised state
     */
    public JsonObject toJson() {
        JsonObject hudJson = new JsonObject();
        putField(hudJson, "scale", new JsonPrimitive(scale));
        putField(hudJson, "anchor", new JsonPrimitive(hudAnchor.name()));
        putField(hudJson, "anchor_offset_x", new JsonPrimitive(anchorOffsetX));
        putField(hudJson, "anchor_offset_y", new JsonPrimitive(anchorOffsetY));
        putField(hudJson, "bottom_anchor_right_aligned", new JsonPrimitive(bottomAnchorRightAligned));
        putField(hudJson, "last_layout_width", new JsonPrimitive(lastLayoutWidth));
        putField(hudJson, "last_layout_height", new JsonPrimitive(lastLayoutHeight));
        return hudJson;
    }

    /**
     * Restores layout state from a profile file. A field that is malformed is skipped rather than aborting the rest, and
     * its stored JSON is kept for the next save.
     *
     * @param hudJson the serialised state
     */
    public void readJson(JsonObject hudJson) {
        rejectedFields.clear();
        readField(hudJson, "scale", new JsonPrimitive(scale), raw -> {
            Float storedScale = readFiniteFloat(raw);
            if (storedScale == null) {
                return false;
            }
            setScale(Math.clamp(storedScale, HudPanel.MIN_SCALE, HudPanel.MAX_SCALE));
            return true;
        });
        readField(hudJson, "anchor", new JsonPrimitive(hudAnchor.name()), raw -> {
            HUDWidgetAnchor anchor = readAnchor(raw);
            if (anchor == null) {
                return false;
            }
            setHudAnchor(anchor);
            return true;
        });
        readField(hudJson, "anchor_offset_x", new JsonPrimitive(anchorOffsetX), raw -> {
            Float storedOffsetX = readFiniteFloat(raw);
            if (storedOffsetX == null) {
                return false;
            }
            setAnchorOffsetX(storedOffsetX);
            return true;
        });
        readField(hudJson, "anchor_offset_y", new JsonPrimitive(anchorOffsetY), raw -> {
            Float storedOffsetY = readFiniteFloat(raw);
            if (storedOffsetY == null) {
                return false;
            }
            setAnchorOffsetY(storedOffsetY);
            return true;
        });
        if (hudJson.has("bottom_anchor_right_aligned")) {
            readField(hudJson, "bottom_anchor_right_aligned", new JsonPrimitive(bottomAnchorRightAligned), raw -> {
                if (!raw.isJsonPrimitive()) {
                    return false;
                }
                setBottomAnchorRightAligned(raw.getAsBoolean());
                return true;
            });
        } else {
            // Layouts saved before the flag existed derived the side from the sign of the offset.
            setBottomAnchorRightAligned(getAnchorOffsetX() < 0f);
        }
        readField(hudJson, "last_layout_width", new JsonPrimitive(lastLayoutWidth), raw -> {
            Float width = readFiniteFloat(raw);
            if (width == null) {
                return false;
            }
            setLastLayoutWidth(width);
            if (width > 0f) {
                setCommittedLayoutWidth(width);
            }
            return true;
        });
        readField(hudJson, "last_layout_height", new JsonPrimitive(lastLayoutHeight), raw -> {
            Float height = readFiniteFloat(raw);
            if (height == null) {
                return false;
            }
            setLastLayoutHeight(height);
            if (height > 0f) {
                setCommittedLayoutHeight(height);
            }
            return true;
        });
    }

    /**
     * Applies one stored field. When the field is present but the applier rejects it, the stored JSON is kept.
     *
     * @param hudJson the serialised state
     * @param key     the field name
     * @param current the JSON this state holds for the field before the stored value is read
     * @param applier applies the stored value and returns false when it cannot be read
     */
    private void readField(JsonObject hudJson, String key, JsonElement current, Predicate<JsonElement> applier) {
        JsonElement raw = hudJson.get(key);
        if (raw == null) {
            return;
        }
        if (!applier.test(raw)) {
            rejectedFields.put(key, new RejectedField(raw.deepCopy(), current));
        }
    }

    /**
     * Adds one field to the JSON being written, using the stored raw value when the field was rejected and is unchanged.
     *
     * @param hudJson the JSON being written
     * @param key     the field name
     * @param current the JSON for the field's current value
     */
    private void putField(JsonObject hudJson, String key, JsonElement current) {
        RejectedField rejected = rejectedFields.get(key);
        if (rejected != null && rejected.fallback().equals(current)) {
            hudJson.add(key, rejected.raw().deepCopy());
            return;
        }
        rejectedFields.remove(key);
        hudJson.add(key, current);
    }

    /**
     * Reads a stored number, returning null when it is not a finite number.
     *
     * @param raw the stored JSON
     * @return the number, or null when it cannot be read
     */
    private static Float readFiniteFloat(JsonElement raw) {
        if (!raw.isJsonPrimitive()) {
            return null;
        }
        try {
            float value = raw.getAsFloat();
            return Float.isFinite(value) ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * Reads a stored anchor name, returning null when it does not name an anchor.
     *
     * @param raw the stored JSON
     * @return the anchor, or null when the name is unknown
     */
    private static HUDWidgetAnchor readAnchor(JsonElement raw) {
        if (!raw.isJsonPrimitive()) {
            return null;
        }
        try {
            return HUDWidgetAnchor.valueOf(raw.getAsString());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
