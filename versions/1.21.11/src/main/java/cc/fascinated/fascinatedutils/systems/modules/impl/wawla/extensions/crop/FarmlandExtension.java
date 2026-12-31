package cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.crop;

import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.WawlaBlockExtension;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Shows the moisture of farmland. The farmland block class is named differently per Minecraft version, so this capability
 * directory holds the 26.x variant and the version that names it differently provides its own.
 */
public class FarmlandExtension extends WawlaBlockExtension<FarmBlock> {
    /**
     * Creates the extension for the vanilla farmland block.
     */
    public FarmlandExtension() {
        super((FarmBlock) Blocks.FARMLAND);
    }

    @Override
    public List<String> getExtension(BlockState blockState) {
        int moisture = blockState.getValue(FarmBlock.MOISTURE);
        return List.of(I18n.get("alumite.wawla.farmland.moisture", moisture, FarmBlock.MAX_MOISTURE));
    }
}
