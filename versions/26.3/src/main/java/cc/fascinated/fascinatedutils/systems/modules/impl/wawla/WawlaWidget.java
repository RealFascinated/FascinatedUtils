package cc.fascinated.fascinatedutils.systems.modules.impl.wawla;

import cc.fascinated.fascinatedutils.platform.gui.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.hud.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.BeehiveExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.ComparatorExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.ComposterExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.CropGrowthExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.DaylightDetectorExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.FarmlandExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.HealthExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.NetherWartExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.RedstoneWireExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.RepeaterExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.SculkSensorExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.SweetBerryExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.TargetExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.hud.WawlaHudPanel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import cc.fascinated.fascinatedutils.platform.hud.TargetProbe;

public class WawlaWidget extends HudHostModule {

    private static final Map<Block, WawlaBlockExtension<?>> BLOCK_EXTENSIONS = new HashMap<>();
    private static final List<WawlaEntityExtension<?>> ENTITY_EXTENSIONS = new ArrayList<>();


    public WawlaWidget(Translator translator, TargetProbe targetProbe, TextService textService) {
        super(translator, textService, ModuleId.WAWLA_WIDGET, "wawla", "WAWLA", HudDefaults.builder().build());
        addAppearanceSettings(false);

        registerBlockExtension(new CropGrowthExtension((CropBlock) Blocks.WHEAT));
        registerBlockExtension(new CropGrowthExtension((CropBlock) Blocks.CARROTS));
        registerBlockExtension(new CropGrowthExtension((CropBlock) Blocks.POTATOES));
        registerBlockExtension(new CropGrowthExtension((CropBlock) Blocks.BEETROOTS));
        registerBlockExtension(new CropGrowthExtension((CropBlock) Blocks.TORCHFLOWER_CROP));
        registerBlockExtension(new NetherWartExtension((NetherWartBlock) Blocks.NETHER_WART));
        registerBlockExtension(new SweetBerryExtension((SweetBerryBushBlock) Blocks.SWEET_BERRY_BUSH));
        registerBlockExtension(new ComposterExtension((ComposterBlock) Blocks.COMPOSTER));
        registerBlockExtension(new BeehiveExtension((BeehiveBlock) Blocks.BEEHIVE));
        registerBlockExtension(new BeehiveExtension((BeehiveBlock) Blocks.BEE_NEST));
        registerBlockExtension(new RepeaterExtension((RepeaterBlock) Blocks.REPEATER));
        registerBlockExtension(new RedstoneWireExtension((RedstoneWireBlock) Blocks.REDSTONE_WIRE));
        registerBlockExtension(new ComparatorExtension((ComparatorBlock) Blocks.COMPARATOR));
        registerBlockExtension(new DaylightDetectorExtension((DaylightDetectorBlock) Blocks.DAYLIGHT_DETECTOR));
        registerBlockExtension(new TargetExtension((TargetBlock) Blocks.TARGET));
        registerBlockExtension(new SculkSensorExtension((SculkSensorBlock) Blocks.SCULK_SENSOR));
        registerBlockExtension(new SculkSensorExtension((SculkSensorBlock) Blocks.CALIBRATED_SCULK_SENSOR));
        registerBlockExtension(new FarmlandExtension((FarmlandBlock) Blocks.FARMLAND));

        registerEntityExtension(new HealthExtension());
        registerHudPanel(new WawlaHudPanel(this, textService, targetProbe));
    }

    /**
     * Registers a block extension that provides extra display data for a specific block.
     *
     * @param extension the extension to register
     */
    public static void registerBlockExtension(WawlaBlockExtension<?> extension) {
        BLOCK_EXTENSIONS.put(extension.getBlock(), extension);
    }

    public static void registerEntityExtension(WawlaEntityExtension<?> extension) {
        ENTITY_EXTENSIONS.add(extension);
    }

    /**
     * The extra lines a registered block extension adds for a block state.
     *
     * @param blockState the block state under the crosshair
     * @return the subtitle lines, empty when no extension is registered for the block
     */
    public static List<String> blockSubtitles(BlockState blockState) {
        WawlaBlockExtension<?> blockExtension = BLOCK_EXTENSIONS.get(blockState.getBlock());
        return blockExtension != null ? blockExtension.getExtension(blockState) : List.of();
    }

    /**
     * The extra lines every registered entity extension adds for an entity.
     *
     * @param entity the entity under the crosshair
     * @return the subtitle lines in registration order
     */
    public static List<String> entitySubtitles(Entity entity) {
        return ENTITY_EXTENSIONS.stream().filter(extension -> extension.matches(entity)).flatMap(extension -> extension.apply(entity).stream()).toList();
    }
}
