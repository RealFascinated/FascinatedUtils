package cc.fascinated.fascinatedutils.systems.config;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.debug.perf.PerfMode;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.systems.config.impl.config.ConfigRepository;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import cc.fascinated.fascinatedutils.systems.config.impl.profiles.ProfileRepository;
import meteordevelopment.orbit.EventHandler;

import java.nio.file.Path;

public class ModConfig {
    private static ModConfig instance;

    private final ProfileRepository profileRepository;
    private final ConfigRepository configRepository;

    public ModConfig(Path dataDirectory, Settings settings) {
        FascinatedEventBus.INSTANCE.subscribe(this);

        ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(dataDirectory.resolve("config.json"), FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
        configManager.load();

        profileRepository = new ProfileRepository(dataDirectory.resolve("profiles"), Constants.GSON, configManager);
        profileRepository.refreshCache();
        if (!profileRepository.profileNameExists(ProfileRepository.DEFAULT_PROFILE_NAME)) {
            profileRepository.createProfile(ProfileRepository.DEFAULT_PROFILE_NAME);
        }

        configRepository = new ConfigRepository(configManager, settings);
        instance = this;
    }

    public static ProfileRepository profiles() {
        return instance.profileRepository;
    }

    public static ConfigRepository config() {
        return instance.configRepository;
    }

    @EventHandler
    private void alumite$onClientStopping(ClientStoppingEvent event) {
        if (PerfMode.isWorldScenario()) {
            return;
        }
        profileRepository.saveActiveProfile();
        configRepository.save();
    }
}
