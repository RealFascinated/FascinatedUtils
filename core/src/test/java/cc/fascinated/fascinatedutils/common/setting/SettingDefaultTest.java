package cc.fascinated.fascinatedutils.common.setting;

import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

class SettingDefaultTest {
	@Test
	void booleanIsDefaultFollowsValueAndResetRestoresIt() {
		BooleanSetting setting = BooleanSetting.builder().id("fullbright").defaultValue(false).build();
		Assertions.assertTrue(setting.isDefault());

		setting.setValue(true);
		Assertions.assertFalse(setting.isDefault());

		setting.resetToDefault();
		Assertions.assertTrue(setting.isDefault());
	}

	@Test
	void wholeNumberSliderDefaultIsDefaultWhenUntouched() {
		SliderSetting slider = SliderSetting.builder().id("reach").defaultValue(5).minValue(0f).maxValue(10f).step(1f).build();
		Assertions.assertTrue(slider.isDefault());

		slider.setValue(7);
		Assertions.assertFalse(slider.isDefault());
	}

	@Test
	void resetToDefaultsRestoresUnboundSettingsAndSkipsBoundOnes() {
		BooleanSetting unbound = BooleanSetting.builder().id("unbound").defaultValue(false).build();
		unbound.setValue(true);

		AtomicBoolean source = new AtomicBoolean(true);
		BooleanSetting bound = BooleanSetting.builder().id("bound").defaultValue(false).bind(source::get, source::set).build();

		Setting.resetToDefaults(List.<Setting<?>>of(unbound, bound));

		Assertions.assertTrue(unbound.isDefault());
		Assertions.assertTrue(source.get());
		Assertions.assertFalse(bound.isDefault());
	}
}
