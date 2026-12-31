package cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions;

import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.WawlaBlockExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.WawlaEntityExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop.BeehiveExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop.ComposterExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop.CropGrowthExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop.FarmlandExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop.NetherWartExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop.SweetBerryExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.entity.HealthExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.entity.TargetExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.redstone.ComparatorExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.redstone.DaylightDetectorExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.redstone.RedstoneWireExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.redstone.RepeaterExtension;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.redstone.SculkSensorExtension;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The block and entity extensions the Wawla panel draws, registered once for the lifetime of the client.
 * Lives with the Minecraft-side target probe, which asks it for the extra lines of the current target.
 */
public class WawlaExtensions {

    private final Map<Block, WawlaBlockExtension<?>> blockExtensions = new HashMap<>();
    private final List<WawlaEntityExtension<?>> entityExtensions = new ArrayList<>();

    /**
     * Registers the default block and entity extensions.
     */
    public WawlaExtensions() {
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
        registerBlockExtension(new RedstoneWireExtension(Blocks.REDSTONE_WIRE));
        registerBlockExtension(new ComparatorExtension((ComparatorBlock) Blocks.COMPARATOR));
        registerBlockExtension(new DaylightDetectorExtension((DaylightDetectorBlock) Blocks.DAYLIGHT_DETECTOR));
        registerBlockExtension(new TargetExtension((TargetBlock) Blocks.TARGET));
        registerBlockExtension(new SculkSensorExtension((SculkSensorBlock) Blocks.SCULK_SENSOR));
        registerBlockExtension(new SculkSensorExtension((SculkSensorBlock) Blocks.CALIBRATED_SCULK_SENSOR));
        registerBlockExtension(new FarmlandExtension());

        entityExtensions.add(new HealthExtension());
    }

    /**
     * Registers a block extension that provides extra display data for a specific block.
     *
     * @param extension the extension to register
     */
    private void registerBlockExtension(WawlaBlockExtension<?> extension) {
        blockExtensions.put(extension.getBlock(), extension);
    }

    /**
     * The extra lines a registered block extension adds for a block state.
     *
     * @param blockState the block state under the crosshair
     * @return the subtitle lines, empty when no extension is registered for the block
     */
    public List<String> blockSubtitles(BlockState blockState) {
        WawlaBlockExtension<?> blockExtension = blockExtensions.get(blockState.getBlock());
        return blockExtension != null ? blockExtension.getExtension(blockState) : List.of();
    }

    /**
     * The extra lines every registered entity extension adds for an entity.
     *
     * @param entity the entity under the crosshair
     * @return the subtitle lines in registration order
     */
    public List<String> entitySubtitles(Entity entity) {
        return entityExtensions.stream().filter(extension -> extension.matches(entity)).flatMap(extension -> extension.apply(entity).stream()).toList();
    }
}
