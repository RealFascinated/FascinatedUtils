package cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions;

import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.WawlaBlockExtension;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class RedstoneWireExtension extends WawlaBlockExtension<RedstoneWireBlock> {
    public RedstoneWireExtension(RedstoneWireBlock block) {
        super(block);
    }

    @Override
    public List<String> getExtension(BlockState blockState) {
        int power = blockState.getValue(RedstoneWireBlock.POWER);
        return List.of(I18n.get("alumite.wawla.redstone_wire.power", power));
    }
}
