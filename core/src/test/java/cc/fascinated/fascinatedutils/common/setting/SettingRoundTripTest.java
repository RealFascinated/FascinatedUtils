package cc.fascinated.fascinatedutils.common.setting;

import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class SettingRoundTripTest {
	@Test
	void booleanValueSurvivesSerializeAndDeserialize() {
		BooleanSetting written = BooleanSetting.builder().id("fullbright").defaultValue(false).build();
		written.setValue(true);
		JsonElement serialized = written.serializeValue();

		BooleanSetting read = BooleanSetting.builder().id("fullbright").defaultValue(false).build();
		read.deserializeValue(serialized);

		Assertions.assertEquals(new JsonPrimitive(true), serialized);
		Assertions.assertTrue(read.isEnabled());
	}
}
