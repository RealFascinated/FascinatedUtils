package cc.fascinated.fascinatedutils.debug.integration.helpers.checks;

import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import lombok.RequiredArgsConstructor;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Tests a filter at the engine boundary. The probe performs the operation and reports whether it succeeded.
 *
 * @param <T> the kind of event sent to the engine
 */
@RequiredArgsConstructor
public class FilterCheck<T> {
    private final Module filter;
    private final Function<T, BooleanSetting> toggle;
    private final Predicate<T> probe;

    /**
     * Checks selective blocking and bypass while disabled, restoring the original settings afterwards.
     *
     * @param blocked the event to suppress
     * @param allowed the control event that must still reach the engine
     */
    public void verify(T blocked, T allowed) {
        BooleanSetting target = toggle.apply(blocked);
        BooleanSetting control = toggle.apply(allowed);
        boolean enabled = filter.isUserEnabled();
        boolean previousTarget = target.isEnabled();
        boolean previousControl = control.isEnabled();
        try {
            filter.setEnabled(true);
            target.setValue(false);
            control.setValue(true);
            expect(blocked, false);
            expect(allowed, true);
            filter.setEnabled(false);
            expect(blocked, true);
            expect(allowed, true);
        } finally {
            target.setValue(previousTarget);
            control.setValue(previousControl);
            filter.setEnabled(enabled);
        }
    }

    private void expect(T event, boolean accepted) {
        if (probe.test(event) != accepted) {
            throw new AssertionError(filter.getModuleKey() + " enabled=" + filter.isEnabled()
                    + " expected " + event + (accepted ? " to pass" : " to be blocked"));
        }
    }
}
