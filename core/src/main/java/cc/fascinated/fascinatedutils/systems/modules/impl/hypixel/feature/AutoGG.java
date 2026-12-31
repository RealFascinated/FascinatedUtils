package cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.feature;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.util.StringUtils;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.chat.ChatMessageEvent;
import cc.fascinated.fascinatedutils.platform.client.thread.MainThread;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.systems.config.io.JsonConfigFile;
import cc.fascinated.fascinatedutils.systems.modules.metadata.Feature;
import cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.HypixelModule;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import meteordevelopment.orbit.EventHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@Slf4j
public class AutoGG extends Feature<HypixelModule> {

    private static final String AUTOGG_TRIGGERS_RESOURCE = "/modules/hypixel/autogg.json";
    private static final List<String> PRIMARY_ANTI_GG_STRINGS = List.of("gg", "GG", "gf", "Good Game", "Good Fight", "Good Round! :D");
    private static final List<String> SECONDARY_ANTI_GG_STRINGS = List.of("Have a good day!", "<3", "AutoGG By Sk1er!", "gf", "Good Fight", "Good Round", ":D", "Well played!", "wp");
    private static final String ANTIGG_STRING_GROUP = buildAntiGGStringGroup();
    private static final Map<String, Pattern> COMPILED_TRIGGER_PATTERNS = new HashMap<>();
    private static final List<AutoGGTrigger> TRIGGERS = loadTriggersFromResource();
    private final MainThread mainThread;
    private final PlayerActions playerActions;
    private long lastAutoGG;

    public AutoGG(HypixelModule module, MainThread mainThread, PlayerActions playerActions) {
        super(module);
        this.mainThread = mainThread;
        this.playerActions = playerActions;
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

    /**
     * Returns the string value of a property, or null when it is missing or not a string.
     *
     * @param object the object that holds the property
     * @param key    the property name
     * @return the string value, or null
     */
    private static String stringProperty(JsonObject object, String key) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return null;
        }
        return element.getAsString();
    }

    private static List<AutoGGTrigger> loadTriggersFromResource() {
        JsonConfigFile configFile = new JsonConfigFile(AUTOGG_TRIGGERS_RESOURCE);
        JsonObject configRoot = configFile.loadAsJsonObject();
        JsonElement rawTriggers = configRoot.get("triggers");
        if (rawTriggers == null || !rawTriggers.isJsonArray()) {
            log.warn("Missing or invalid AutoGG trigger resource {}, triggers disabled.", AUTOGG_TRIGGERS_RESOURCE);
            return Collections.emptyList();
        }
        List<AutoGGTrigger> loadedTriggers = new ArrayList<>();
        for (JsonElement triggerEntry : rawTriggers.getAsJsonArray()) {
            if (!triggerEntry.isJsonObject()) {
                continue;
            }
            JsonObject triggerObject = triggerEntry.getAsJsonObject();
            String typeString = stringProperty(triggerObject, "type");
            String patternString = stringProperty(triggerObject, "pattern");
            if (typeString == null || patternString == null || patternString.isBlank()) {
                continue;
            }
            try {
                AutoGGType triggerType = AutoGGType.valueOf(typeString.trim().toUpperCase(Locale.ROOT));
                loadedTriggers.add(new AutoGGTrigger(triggerType, patternString));
            } catch (IllegalArgumentException exception) {
                log.warn("Skipping AutoGG trigger with unknown type '{}' in {}", typeString, AUTOGG_TRIGGERS_RESOURCE);
            }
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
                        Constants.SCHEDULED_POOL.schedule(() -> mainThread.execute(() -> playerActions.sendCommand("ac gg")), 1, TimeUnit.SECONDS);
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
