package cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.feature;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.util.StringUtils;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.chat.ChatMessageEvent;
import cc.fascinated.fascinatedutils.platform.client.MainThread;
import cc.fascinated.fascinatedutils.platform.client.MinecraftMainThread;
import cc.fascinated.fascinatedutils.platform.client.MinecraftPlayerActions;
import cc.fascinated.fascinatedutils.platform.client.PlayerActions;
import cc.fascinated.fascinatedutils.systems.config.io.YMLConfigFile;
import cc.fascinated.fascinatedutils.systems.modules.Feature;
import cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.HypixelModule;
import meteordevelopment.orbit.EventHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@Slf4j
public class AutoGG extends Feature<HypixelModule> {

    private static final String AUTOGG_TRIGGERS_RESOURCE = "/modules/hypixel/autogg.yml";
    private static final List<String> PRIMARY_ANTI_GG_STRINGS = List.of("gg", "GG", "gf", "Good Game", "Good Fight", "Good Round! :D");
    private static final List<String> SECONDARY_ANTI_GG_STRINGS = List.of("Have a good day!", "<3", "AutoGG By Sk1er!", "gf", "Good Fight", "Good Round", ":D", "Well played!", "wp");
    private static final String ANTIGG_STRING_GROUP = buildAntiGGStringGroup();
    private static final Map<String, Pattern> COMPILED_TRIGGER_PATTERNS = new HashMap<>();
    private static final List<AutoGGTrigger> TRIGGERS = loadTriggersFromResource();
    private static final MainThread MAIN_THREAD = new MinecraftMainThread();
    private static final PlayerActions PLAYER_ACTIONS = new MinecraftPlayerActions();
    private long lastAutoGG;

    public AutoGG(HypixelModule module) {
        super(module);
        FascinatedEventBus.INSTANCE.subscribe(this);
    }

    private static String buildAntiGGStringGroup() {
        Set<String> antiGGStrings = new LinkedHashSet<>(PRIMARY_ANTI_GG_STRINGS);
        antiGGStrings.addAll(SECONDARY_ANTI_GG_STRINGS);
        return String.join("|", antiGGStrings);
    }

    private static Pattern triggerPattern(String pattern) {
        return COMPILED_TRIGGER_PATTERNS.computeIfAbsent(pattern, rawPattern -> Pattern.compile(rawPattern.replace("${antigg_strings}", ANTIGG_STRING_GROUP)));
    }

    private static List<AutoGGTrigger> loadTriggersFromResource() {
        YMLConfigFile configFile = new YMLConfigFile(AUTOGG_TRIGGERS_RESOURCE);
        Map<String, Object> configRoot = configFile.loadAsMap();
        Object rawTriggers = configRoot.get("triggers");
        if (!(rawTriggers instanceof List<?> triggersList)) {
            log.warn("Missing or invalid AutoGG trigger resource {}, triggers disabled.", AUTOGG_TRIGGERS_RESOURCE);
            return Collections.emptyList();
        }
        List<AutoGGTrigger> loadedTriggers = new ArrayList<>();
        try {
            for (Object triggerEntry : triggersList) {
                if (!(triggerEntry instanceof Map<?, ?> triggerMap)) {
                    continue;
                }
                Object typeValue = triggerMap.get("type");
                Object patternValue = triggerMap.get("pattern");
                if (!(typeValue instanceof String typeString) || !(patternValue instanceof String patternString)) {
                    continue;
                }
                if (patternString.isBlank()) {
                    continue;
                }
                try {
                    AutoGGType triggerType = AutoGGType.valueOf(typeString.trim().toUpperCase(Locale.ROOT));
                    loadedTriggers.add(new AutoGGTrigger(triggerType, patternString));
                } catch (IllegalArgumentException exception) {
                    log.warn("Skipping AutoGG trigger with unknown type '{}' in {}", typeString, AUTOGG_TRIGGERS_RESOURCE);
                }
            }
        } catch (Exception exception) {
            log.warn("Failed to load AutoGG triggers from {}, triggers disabled: {}", AUTOGG_TRIGGERS_RESOURCE, exception.toString());
            return Collections.emptyList();
        }
        if (loadedTriggers.isEmpty()) {
            log.warn("AutoGG trigger resource {} has no valid triggers, triggers disabled.", AUTOGG_TRIGGERS_RESOURCE);
            return Collections.emptyList();
        }
        return List.copyOf(loadedTriggers);
    }

    @EventHandler
    public void onChatMessage(ChatMessageEvent event) {
        if (!getModule().isEnabled() || getModule().getAutoGG().isDisabled() || !getModule().isOnHypixel()) {
            return;
        }
        // The cooldown only limits sending our own "gg"; other players' gg messages must still be filtered during it.
        boolean onCooldown = System.currentTimeMillis() - lastAutoGG < 10_000;

        String message = StringUtils.stripColors(event.getRawMessage());
        for (AutoGGTrigger trigger : TRIGGERS) {
            switch (trigger.type) {
                case ANTI_GG, ANTI_KARMA -> {
                    if (triggerPattern(trigger.pattern).matcher(message).matches()) {
                        event.setCancelled(true);
                        return;
                    }
                }
                case NORMAL, CASUAL -> {
                    if (!onCooldown && triggerPattern(trigger.pattern).matcher(message).matches()) {
                        lastAutoGG = System.currentTimeMillis();
                        // Hop back to the main thread: sending a command touches connection state.
                        Constants.SCHEDULED_POOL.schedule(() -> MAIN_THREAD.execute(() -> PLAYER_ACTIONS.sendCommand("ac gg")), 1, TimeUnit.SECONDS);
                        return;
                    }
                }
            }
        }
    }

    private enum AutoGGType {
        NORMAL, CASUAL, ANTI_GG, ANTI_KARMA
    }

    private record AutoGGTrigger(AutoGGType type, String pattern) {}
}
