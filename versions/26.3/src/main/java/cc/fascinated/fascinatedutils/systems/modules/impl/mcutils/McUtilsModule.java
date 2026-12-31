package cc.fascinated.fascinatedutils.systems.modules.impl.mcutils;

import cc.fascinated.fascinatedutils.platform.gui.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.event.impl.packet.PacketReceiveEvent;
import cc.fascinated.fascinatedutils.systems.hud.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.mcutils.hud.McUtilsHudPanel;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Locale;
import com.mojang.authlib.GameProfile;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

@Slf4j
public class McUtilsModule extends HudHostModule {

    private static final int MAX_NAMES = 50_000;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private final ConcurrentLinkedQueue<String> toSubmit = new ConcurrentLinkedQueue<>();
    private final LinkedHashSet<String> submittedNames = new LinkedHashSet<>(MAX_NAMES * 2);

    private final BooleanSetting submitPlayers = BooleanSetting.builder().id("submit_players").defaultValue(true).build();
    // Keeps the module (and its name submission) running while the HUD panel is hidden, which is the default.
    @Getter
    private final BooleanSetting showHud = BooleanSetting.builder().id("hud_panel_visible_mcutils").defaultValue(false).build();

    private volatile long initialCount = -1;
    @Getter
    private volatile long submittedCount = -1;


    public McUtilsModule(Translator translator, TextService textService) {
        super(translator, textService, ModuleId.MCUTILS, "mcutils", "McUtils", HudDefaults.builder().defaultState(true).build());
        addSetting(submitPlayers);
        addSetting(showHud);
        addAppearanceSettings(true);
        registerHudPanel(new McUtilsHudPanel(this, textService));

        Constants.SCHEDULED_POOL.scheduleAtFixedRate(() -> {
            try {
                this.submitPending();
            } catch (Exception exception) {
                log.error("Scheduled McUtils submit failed", exception);
            }
        }, 0, 1, TimeUnit.MINUTES);
        Constants.SCHEDULED_POOL.scheduleAtFixedRate(() -> {
            try {
                this.fetchStats();
            } catch (Exception exception) {
                log.error("Scheduled McUtils stats fetch failed", exception);
            }
        }, 0, 10, TimeUnit.SECONDS);
    }

    private void submitPending() {
        if (!isEnabled() || !submitPlayers.getValue()) {
            return;
        }
        // Names whose Mojang lookup succeeded; they are marked as submitted and re-queued if the submit fails.
        List<String> processedNames = new ArrayList<>();
        try {
            List<String> names = new ArrayList<>();
            Set<String> seenInDrain = new HashSet<>();
            String name;
            while ((name = toSubmit.poll()) != null) {
                String normalized = name.toLowerCase(Locale.ROOT);
                if (!submittedNames.contains(normalized) && seenInDrain.add(normalized)) {
                    names.add(name);
                }
            }

            if (names.isEmpty()) {
                return;
            }

            // Evict oldest entries before adding new ones so we never exceed the cap.
            int overflow = (submittedNames.size() + names.size()) - MAX_NAMES;
            if (overflow > 0) {
                var iterator = submittedNames.iterator();
                for (int i = 0; i < overflow && iterator.hasNext(); i++) {
                    iterator.next();
                    iterator.remove();
                }
            }

            // Validate names against Mojang in batches of 10. A batch is marked as submitted only once its
            // lookup succeeded, so names from a failed (e.g. rate limited) batch are retried next cycle.
            List<UUID> validatedUuids = new ArrayList<>();
            for (int batchStart = 0; batchStart < names.size(); batchStart += 10) {
                List<String> batch = names.subList(batchStart, Math.min(batchStart + 10, names.size()));
                try {
                    validatedUuids.addAll(lookupUuids(batch));
                } catch (Exception exception) {
                    log.warn("McUtils name lookup failed, retrying later: {}", exception.toString());
                    toSubmit.addAll(names.subList(batchStart, names.size()));
                    break;
                }
                for (String validated : batch) {
                    submittedNames.add(validated.toLowerCase(Locale.ROOT));
                    processedNames.add(validated);
                }
            }

            if (validatedUuids.isEmpty()) {
                return;
            }

            Minecraft client = Minecraft.getInstance();
            GameProfile player = client.getGameProfile();

            SubmitPlayers payload = new SubmitPlayers(validatedUuids, player.id());
            String json = Constants.GSON.toJson(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI("https://mc.fascinated.cc/api/players/submit"))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("McUtils submit returned HTTP " + response.statusCode());
            }
            log.info("Submitted {} UUIDs!", validatedUuids.size());
        } catch (Exception exception) {
            log.error("Failed to submit UUIDs to McUtils", exception);
            for (String processed : processedNames) {
                submittedNames.remove(processed.toLowerCase(Locale.ROOT));
                toSubmit.add(processed);
            }
        }
    }

    private List<UUID> lookupUuids(List<String> names) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI("https://api.minecraftservices.com/minecraft/profile/lookup/bulk/byname"))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(Constants.GSON.toJson(names)))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Mojang name lookup returned HTTP " + response.statusCode());
        }
        List<UUID> uuids = new ArrayList<>();
        for (var element : Constants.GSON.fromJson(response.body(), JsonArray.class)) {
            String id = element.getAsJsonObject().get("id").getAsString();
            uuids.add(UUID.fromString(id.replaceFirst(
                    "(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5")));
        }
        return uuids;
    }

    private void fetchStats() {
        if (!isEnabled()) {
            return;
        }
        try {
            Minecraft client = Minecraft.getInstance();
            GameProfile player = client.getGameProfile();
            String uuid = player.id().toString();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI("https://mc.fascinated.cc/api/players/%s?type=full".formatted(uuid)))
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();

            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("McUtils player stats returned HTTP {}", response.statusCode());
                return;
            }
            JsonObject json = Constants.GSON.fromJson(response.body(), JsonObject.class);
            long count = json.get("submittedUuids").getAsLong();

            if (initialCount == -1) {
                initialCount = count;
            }
            submittedCount = count;
        } catch (Exception exception) {
            log.error("Failed to fetch McUtils player stats", exception);
        }
    }

    public long getSessionDelta() {
        if (initialCount == -1 || submittedCount == -1) {
            return 0;
        }
        return submittedCount - initialCount;
    }

    @EventHandler
    public void onPacket(PacketReceiveEvent event) {
        if (!isEnabled() || !submitPlayers.getValue()) {
            return;
        }
        Packet<?> packet = event.packet();
        if (!(packet instanceof ClientboundPlayerInfoUpdatePacket infoUpdatePacket)) {
            return;
        }

        for (ClientboundPlayerInfoUpdatePacket.Entry entry : infoUpdatePacket.entries()) {
            GameProfile profile = entry.profile();
            if (profile == null) {
                continue;
            }
            UUID id = profile.id();
            // Skip Geyser (Bedrock) players - their UUIDs start with 00000000.
            if (id.toString().startsWith("00000000")) {
                continue;
            }
            // Skip empty names - usually found in servers with custom tabs.
            if (profile.name().trim().isEmpty()) {
                continue;
            }
            toSubmit.add(profile.name());
        }
    }

    private record SubmitPlayers(List<UUID> uuids, UUID submittedBy) { }
}
