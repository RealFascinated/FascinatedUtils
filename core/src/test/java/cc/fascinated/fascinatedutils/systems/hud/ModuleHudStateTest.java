package cc.fascinated.fascinatedutils.systems.hud;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Checks that a HUD layout with unreadable fields loads the readable ones and keeps the unreadable JSON on save.
 */
class ModuleHudStateTest {

	/**
	 * A malformed field does not stop the fields after it from loading, and its stored JSON is written back on save.
	 */
	@Test
	void malformedFieldsKeepTheirStoredJsonOnSave() {
		JsonObject stored = JsonParser.parseString("{\"scale\": \"big\", \"anchor\": \"NOWHERE\", \"anchor_offset_x\": 12, \"anchor_offset_y\": 7}").getAsJsonObject();
		ModuleHudState state = new ModuleHudState();

		state.readJson(stored);

		Assertions.assertEquals(12f, state.getAnchorOffsetX());
		Assertions.assertEquals(7f, state.getAnchorOffsetY());
		JsonObject written = state.toJson();
		Assertions.assertEquals(new JsonPrimitive("big"), written.get("scale"));
		Assertions.assertEquals(new JsonPrimitive("NOWHERE"), written.get("anchor"));
		Assertions.assertEquals(new JsonPrimitive(12f), written.get("anchor_offset_x"));
	}

	/**
	 * Once a rejected field is changed, the new value replaces the stored JSON on save.
	 */
	@Test
	void changedFieldReplacesStoredJsonOnSave() {
		ModuleHudState state = new ModuleHudState();
		state.readJson(JsonParser.parseString("{\"scale\": \"big\"}").getAsJsonObject());

		state.setScale(2f);

		Assertions.assertEquals(new JsonPrimitive(2f), state.toJson().get("scale"));
	}
}
