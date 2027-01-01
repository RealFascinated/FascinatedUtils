package cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.redstone;

import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.WawlaBlockExtension;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class RedstoneWireExtension extends WawlaBlockExtension<Block> {
    public RedstoneWireExtension(Block block) {
        super(block);
    }

    @Override
    public List<String> getExtension(BlockState blockState) {
        int power = blockState.getValue(BlockStateProperties.POWER);
        return List.of(I18n.get("alumite.wawla.redstone_wire.power", power));
    }
}
