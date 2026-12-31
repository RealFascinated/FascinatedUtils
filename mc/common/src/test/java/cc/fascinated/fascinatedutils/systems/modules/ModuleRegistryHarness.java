package cc.fascinated.fascinatedutils.systems.modules;

import cc.fascinated.fascinatedutils.platform.GameViews;
import cc.fascinated.fascinatedutils.platform.Platform;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.capability.ShaderPackStatus;
import cc.fascinated.fascinatedutils.platform.client.camera.CameraControl;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import cc.fascinated.fascinatedutils.platform.client.session.WorldIdentity;
import cc.fascinated.fascinatedutils.platform.client.sound.SoundControl;
import cc.fascinated.fascinatedutils.platform.client.thread.MainThread;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.ModInstall;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.environment.desktop.Desktop;
import cc.fascinated.fascinatedutils.platform.environment.resource.ResourceReload;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.Screens;
import cc.fascinated.fascinatedutils.platform.gui.screen.WindowMetrics;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.hud.status.EquipmentView;
import cc.fascinated.fascinatedutils.platform.hud.status.StatusEffectView;
import cc.fascinated.fascinatedutils.platform.hud.target.TargetProbe;
import cc.fascinated.fascinatedutils.platform.hud.view.BossBarView;
import cc.fascinated.fascinatedutils.platform.hud.view.SidebarView;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Registers the real module list once per test JVM, with every platform service replaced by a stub that answers zero
 * values. The module constructors only store their services, so the registered modules, their setting keys and their
 * default values are the real ones.
 */
public class ModuleRegistryHarness {
	/**
	 * Holds the data directory the registry was initialised with, created on first use.
	 */
	private static Path dataDirectory;

	private ModuleRegistryHarness() {
	}

	/**
	 * Registers the modules if this JVM has not done so yet, and returns the registered list.
	 *
	 * @return every registered module, in registry order
	 * @throws IOException if the temporary data directory cannot be created
	 */
	public static synchronized List<Module> registeredModules() throws IOException {
		if (dataDirectory == null) {
			dataDirectory = Files.createTempDirectory("alumite-module-registry");
			initialize(dataDirectory);
		}
		return ModuleRegistry.INSTANCE.getModules();
	}

	/**
	 * Initialises the registry with stubbed platform services.
	 *
	 * @param registryDataDirectory the directory the registry writes its config and profiles into
	 */
	private static void initialize(Path registryDataDirectory) {
		BuildInfo buildInfo = new BuildInfo("test", "test", true);
		ModInstall install = new ModInstall(registryDataDirectory, registryDataDirectory, Optional.empty());
		Platform platform = new Platform(buildInfo, install, stub(PlatformCapabilities.class), stub(Translator.class),
				stub(WindowMetrics.class), stub(Keybinds.class), stub(TextService.class), stub(GuiAssets.class),
				stub(ChatDecorator.class), stub(Desktop.class), stub(ClientView.class), stub(PlayerView.class),
				stub(PlayerActions.class), stub(SessionService.class), stub(ChatLog.class), stub(CameraControl.class),
				stub(SoundControl.class), stub(MainThread.class), stub(WorldIdentity.class), stub(ShaderPackStatus.class),
				stub(ResourceReload.class));
		// Fixed lists: particle and sound filters build one setting per entry, so the goldens depend on these ids.
		GameViews gameViews = new GameViews(stub(SidebarView.class), stub(TargetProbe.class), stub(EquipmentView.class),
				stub(BossBarView.class), stub(StatusEffectView.class),
				List.of(AssetId.parse("minecraft:flame"), AssetId.parse("minecraft:heart")),
				List.of(AssetId.parse("minecraft:ui.button.click"), AssetId.parse("minecraft:entity.item.pickup")));
		UiScale uiScale = new UiScale(platform.window(), () -> 1.0);
		ScreenContext screenContext = new ScreenContext(stub(Screens.class), uiScale, stub(TextInput.class), platform.text(),
				() -> { }, new ToastManager(new UiOverlays(platform.text(), uiScale)));
		Settings settings = new Settings(platform.translator(), platform.capabilities(), platform.keybinds(), screenContext, () -> { });
		WaypointRepository waypointRepository = new WaypointRepository(registryDataDirectory.resolve("waypoints.json"),
				platform.client(), platform.world());
		ModuleRegistry.INSTANCE.initialize(registryDataDirectory, platform, gameViews, () -> false, screenContext, settings,
				uiScale, waypointRepository);
	}

	/**
	 * Builds a stub for a service type. Interfaces become proxies whose methods return zero values; collections become
	 * empty ones.
	 *
	 * @param type the service type
	 * @param <T>  the service type
	 * @return the stub
	 */
	static <T> T stub(Class<T> type) {
		return type.cast(zeroValueOf(type));
	}

	/**
	 * The value a stubbed method returns for a type: zero for primitives, empty for strings and collections, a nested stub
	 * for other interfaces, and null for everything else.
	 *
	 * @param type the return type
	 * @return the zero value
	 */
	private static Object zeroValueOf(Class<?> type) {
		if (type == boolean.class) {
			return false;
		}
		if (type == int.class) {
			return 0;
		}
		if (type == long.class) {
			return 0L;
		}
		if (type == double.class) {
			return 0.0;
		}
		if (type == float.class) {
			return 0.0f;
		}
		if (type == String.class) {
			return "";
		}
		if (type == List.class) {
			return List.of();
		}
		if (type == Set.class) {
			return Set.of();
		}
		if (type == Map.class) {
			return Map.of();
		}
		if (type == Optional.class) {
			return Optional.empty();
		}
		if (type.isInterface()) {
			return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, arguments) -> {
				if (method.getDeclaringClass() == Object.class) {
					return switch (method.getName()) {
						case "equals" -> proxy == arguments[0];
						case "hashCode" -> System.identityHashCode(proxy);
						default -> "stub of " + type.getSimpleName();
					};
				}
				return zeroValueOf(method.getReturnType());
			});
		}
		return null;
	}
}
