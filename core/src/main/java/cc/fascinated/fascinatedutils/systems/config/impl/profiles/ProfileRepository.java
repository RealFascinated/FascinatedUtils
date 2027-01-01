package cc.fascinated.fascinatedutils.systems.config.impl.profiles;

import cc.fascinated.fascinatedutils.systems.config.io.AtomicFiles;
import cc.fascinated.fascinatedutils.systems.config.io.JsonOverlay;
import cc.fascinated.fascinatedutils.systems.config.ConfigManager;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

@RequiredArgsConstructor
@Slf4j
public class ProfileRepository {
    public static final String DEFAULT_PROFILE_NAME = "Default";

    @Getter
    private final Path profilesDirectory;
    private final Gson gson;
    private final ConfigManager<FascinatedConfig> configManager;

    private List<Profile> cachedProfiles = new ArrayList<>();
    private boolean profileLoadInProgress;

    /**
     * True when the active profile's file is on disk but could not be loaded. It is then left alone, and no other profile
     * is created or made active in its place.
     */
    @Getter
    private boolean activeProfileUnloadable;

    public void loadActiveProfile() {
        Optional<Profile> activeProfile = getActiveProfile();
        if (activeProfile.isEmpty()) {
            return;
        }
        applyModuleStates(activeProfile.get(), ModuleRegistry.INSTANCE.getModules());
    }

    /**
     * Resets every module, then applies the stored state of the profile. A profile written by a newer build applies
     * nothing, and a module blob written by a newer module version is skipped, so both stay in the file for the next save.
     *
     * @param profile the profile whose stored state is applied
     * @param modules the modules this build knows
     */
    void applyModuleStates(Profile profile, List<Module> modules) {
        boolean profileApplies = profile.getProfileVersion() <= Profile.SUPPORTED_VERSION;
        if (!profileApplies) {
            log.warn("Profile {} has profile_version {}, newer than supported {}; not applying it", profile.getProfileId(), profile.getProfileVersion(), Profile.SUPPORTED_VERSION);
        }
        JsonObject moduleStates = profile.getSettings();
        profileLoadInProgress = true;
        try {
            for (Module module : modules) {
                module.resetToDefault();
                JsonElement element = moduleStates.get(module.getModuleKey());
                if (!profileApplies || element == null || !element.isJsonObject() || isNewerThan(element.getAsJsonObject(), module)) {
                    continue;
                }
                try {
                    module.deserialize(element, gson);
                } catch (Exception error) {
                    log.warn("Failed to apply module settings for {}: {}", module.getModuleKey(), error.toString());
                }
            }
        } finally {
            profileLoadInProgress = false;
        }
    }

    public void saveActiveProfile() {
        if (profileLoadInProgress) {
            return;
        }
        Optional<Profile> activeProfile = getActiveProfile();
        if (activeProfile.isEmpty()) {
            return;
        }
        Profile profile = activeProfile.get();
        profile.setSettings(overlayModuleStates(profile.getSettings(), ModuleRegistry.INSTANCE.getModules()));
        saveProfile(profile);
    }

    /**
     * Serialises every module's known settings, each stamped with its {@code version} field, as stored in an empty profile.
     *
     * @return one settings blob per module key
     */
    public JsonObject captureModuleSettings() {
        return overlayModuleStates(new JsonObject(), ModuleRegistry.INSTANCE.getModules());
    }

    public void saveModule(Module module) {
        if (profileLoadInProgress) {
            return;
        }
        Optional<Profile> activeProfile = getActiveProfile();
        if (activeProfile.isEmpty()) {
            return;
        }
        Profile profile = activeProfile.get();
        profile.setSettings(overlayModuleStates(profile.getSettings(), List.of(module)));
        saveProfile(profile);
    }

    /**
     * Writes the known state of each module over the stored blob for that module key. Module keys and setting keys
     * this build does not know are kept. A blob written by a newer module version is kept unchanged.
     *
     * @param base    the stored module states of the profile being written; not modified
     * @param modules the modules whose state is written
     * @return a new object holding the merged module states
     */
    JsonObject overlayModuleStates(JsonObject base, List<Module> modules) {
        JsonObject merged = base.deepCopy();
        for (Module module : modules) {
            String moduleKey = module.getModuleKey();
            JsonElement storedElement = base.get(moduleKey);
            JsonObject stored = storedElement != null && storedElement.isJsonObject() ? storedElement.getAsJsonObject() : new JsonObject();
            if (isNewerThan(stored, module)) {
                continue;
            }
            JsonObject blob = module.serialize(gson).getAsJsonObject();
            blob.addProperty("version", module.getVersion());
            merged.add(moduleKey, JsonOverlay.INSTANCE.overlay(stored, blob));
        }
        return merged;
    }

    /**
     * Whether a stored module blob was written by a newer module version than this build supports.
     *
     * @param moduleBlob the stored blob for the module
     * @param module     the module the blob belongs to
     * @return true when the blob's {@code version} is greater than the module's version
     */
    private static boolean isNewerThan(JsonObject moduleBlob, Module module) {
        JsonElement storedVersion = moduleBlob.get("version");
        return storedVersion != null && storedVersion.isJsonPrimitive() && storedVersion.getAsJsonPrimitive().isNumber() && storedVersion.getAsInt() > module.getVersion();
    }

    public void refreshCache() {
        cachedProfiles = loadAllFromDisk();
        UUID activeId = getActiveProfileId().orElse(null);
        boolean activeMissing = activeId == null || cachedProfiles.stream().noneMatch(profile -> profile.getProfileId().equals(activeId));
        activeProfileUnloadable = activeMissing && activeId != null && Files.exists(profilesDirectory.resolve(activeId + ".json"));
        if (activeProfileUnloadable) {
            // The active profile file exists but failed to load; keep the file and the active id untouched.
            log.error("Active profile {} exists on disk but could not be loaded; leaving it untouched", activeId);
            return;
        }
        if (!cachedProfiles.isEmpty() && activeMissing) {
            setActiveProfileId(cachedProfiles.getFirst().getProfileId());
        }
    }

    /**
     * Creates the {@code Default} profile when no profile has that name. Nothing is created while the active profile is
     * on disk but unreadable, because a new profile would take its place as the active one.
     */
    public void ensureDefaultProfile() {
        if (!activeProfileUnloadable && !profileNameExists(DEFAULT_PROFILE_NAME)) {
            createProfile(DEFAULT_PROFILE_NAME);
        }
    }

    public List<Profile> listProfiles() {
        return Collections.unmodifiableList(cachedProfiles);
    }

    public Optional<UUID> getActiveProfileId() {
        return Optional.ofNullable(configManager.getCurrent().activeProfileId());
    }

    public void setActiveProfileId(UUID id) {
        FascinatedConfig current = configManager.getCurrent();
        configManager.updateAndSave(new FascinatedConfig(id, current.globalSettings()));
    }

    public Optional<Profile> getActiveProfile() {
        UUID activeId = configManager.getCurrent().activeProfileId();
        if (activeId == null) {
            return Optional.empty();
        }
        return cachedProfiles.stream().filter(profile -> profile.getProfileId().equals(activeId)).findFirst();
    }

    public boolean switchActiveProfile(UUID nextProfileId) {
        if (cachedProfiles.stream().noneMatch(profile -> profile.getProfileId().equals(nextProfileId))) {
            return false;
        }
        saveActiveProfile();
        setActiveProfileId(nextProfileId);
        loadActiveProfile();
        return true;
    }

    public boolean isDefaultProfile(UUID profileId) {
        return cachedProfiles.stream().anyMatch(profile -> profile.getProfileId().equals(profileId) && DEFAULT_PROFILE_NAME.equals(profile.getProfileName()));
    }

    /**
     * Whether any profile already has this name, ignoring case and surrounding spaces.
     *
     * @param profileName the name to look for
     * @return true when a profile has the name
     */
    public boolean profileNameExists(String profileName) {
        return nameMatchesAnyProfile(profileName, null);
    }

    /**
     * Whether a profile other than the given one already has this name, ignoring case and surrounding spaces. A profile
     * may therefore be renamed to another capitalisation of its own name.
     *
     * @param profileName the name to look for
     * @param profileId   the profile being renamed, which is not counted as a clash
     * @return true when a different profile has the name
     */
    public boolean profileNameTakenByOtherProfile(String profileName, UUID profileId) {
        return nameMatchesAnyProfile(profileName, profileId);
    }

    /**
     * Compares a name with every cached profile except the one with the ignored id.
     *
     * @param profileName the name to look for, which may be null
     * @param ignoredId   the profile id to skip, or null to skip none
     * @return true when a compared profile has the same name
     */
    private boolean nameMatchesAnyProfile(String profileName, UUID ignoredId) {
        if (profileName == null) {
            return false;
        }
        String normalized = profileName.trim().toLowerCase(java.util.Locale.ROOT);
        return cachedProfiles.stream()
                .filter(profile -> ignoredId == null || !profile.getProfileId().equals(ignoredId))
                .anyMatch(profile -> profile.getProfileName().trim().toLowerCase(java.util.Locale.ROOT).equals(normalized));
    }

    public Profile createProfile(String requestedName) {
        String profileName = requestedName == null || requestedName.isBlank() ? "Profile" : requestedName.trim();
        Profile created = new Profile(UUID.randomUUID(), profileName, 1, new JsonObject());
        saveProfile(created);
        UUID activeId = configManager.getCurrent().activeProfileId();
        if (!activeProfileUnloadable && (activeId == null || cachedProfiles.stream().noneMatch(profile -> profile.getProfileId().equals(activeId)))) {
            setActiveProfileId(created.getProfileId());
        }
        cachedProfiles = new ArrayList<>(cachedProfiles);
        cachedProfiles.add(created);
        cachedProfiles.sort((profileA, profileB) -> profileA.getProfileName().compareToIgnoreCase(profileB.getProfileName()));
        return created;
    }

    public boolean renameProfile(UUID profileId, String newName) {
        if (newName == null || newName.isBlank() || profileNameTakenByOtherProfile(newName, profileId)) {
            return false;
        }
        for (Profile profile : cachedProfiles) {
            if (profile.getProfileId().equals(profileId)) {
                profile.setProfileName(newName.trim());
                saveProfile(profile);
                return true;
            }
        }
        return false;
    }

    public boolean deleteProfile(UUID profileId) {
        if (isDefaultProfile(profileId)) {
            return false;
        }
        Path profilePath = profilesDirectory.resolve(profileId + ".json");
        if (!Files.isRegularFile(profilePath)) {
            return false;
        }
        try {
            Files.delete(profilePath);
        } catch (IOException error) {
            log.warn("Failed to delete profile file {}: {}", profileId, error.toString());
            return false;
        }
        cachedProfiles = cachedProfiles.stream().filter(profile -> !profile.getProfileId().equals(profileId)).toList();
        if (profileId.equals(configManager.getCurrent().activeProfileId())) {
            setActiveProfileId(cachedProfiles.isEmpty() ? null : cachedProfiles.getFirst().getProfileId());
            loadActiveProfile();
        }
        return true;
    }

    public void saveProfile(Profile profile) {
        writeProfile(profile, profilesDirectory);
    }

    /**
     * Writes a profile atomically into a directory. Keys already in the file that this build does not know are kept.
     * A profile written by a newer build is never written, so its file stays untouched.
     *
     * @param profile   the profile to write
     * @param directory the directory that holds profile files
     */
    public void writeProfile(Profile profile, Path directory) {
        if (profile.getProfileVersion() > Profile.SUPPORTED_VERSION) {
            log.warn("Not saving profile {}: profile_version {} is newer than supported {}", profile.getProfileId(), profile.getProfileVersion(), Profile.SUPPORTED_VERSION);
            return;
        }
        Path profilePath = profile.resolveFilePath(directory);
        JsonObject known = profile.serialize(gson).getAsJsonObject();
        JsonObject merged = JsonOverlay.INSTANCE.overlay(JsonOverlay.INSTANCE.readStored(profilePath), known);
        try {
            AtomicFiles.INSTANCE.writeAtomically(profilePath, merged, gson);
        } catch (IOException error) {
            log.warn("Failed to save profile {}: {}", profile.getProfileId(), error.toString());
        }
    }

    private List<Profile> loadAllFromDisk() {
        if (!Files.isDirectory(profilesDirectory)) {
            return new ArrayList<>();
        }
        List<Profile> profiles = new ArrayList<>();
        try (Stream<Path> entries = Files.list(profilesDirectory)) {
            entries.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(path -> {
                try {
                    String json = Files.readString(path, StandardCharsets.UTF_8);
                    JsonElement element = gson.fromJson(json, JsonElement.class);
                    if (element == null || !element.isJsonObject()) {
                        throw new JsonParseException("Profile is not a JSON object: " + path);
                    }
                    profiles.add(Profile.defaults().deserialize(element, gson));
                } catch (JsonParseException error) {
                    quarantineCorruptProfile(path, error);
                } catch (Exception error) {
                    log.warn("Failed to load profile from {}: {}", path, error.toString());
                }
            });
        } catch (IOException error) {
            log.warn("Failed to list profiles directory: {}", error.toString());
        }
        profiles.sort((profileA, profileB) -> profileA.getProfileName().compareToIgnoreCase(profileB.getProfileName()));
        return profiles;
    }

    /**
     * Moves an unparseable profile file aside so it is kept for recovery instead of being overwritten.
     *
     * @param path  the profile file that failed to parse
     * @param error the parse failure
     */
    private void quarantineCorruptProfile(Path path, Exception error) {
        try {
            Path corruptPath = AtomicFiles.INSTANCE.quarantine(path, false);
            log.warn("Profile {} is corrupt ({}); moved to {}", path, error.toString(), corruptPath);
        } catch (IOException moveError) {
            log.warn("Profile {} is corrupt ({}) and could not be moved aside: {}", path, error.toString(), moveError.toString());
        }
    }
}

