package cc.fascinated.fascinatedutils.platform.hud.target;

import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.ResolvableProfile;
import cc.fascinated.fascinatedutils.mixininterface.MultiPlayerGameModeAccess;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcons;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.WawlaExtensions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Probes the vanilla crosshair target. The target's text and icon are rebuilt only when the block state or the entity's
 * health changes, so an unchanged target costs one raycast-result read per frame.
 */
public class MinecraftTargetProbe implements TargetProbe {

    private static final Object PREVIEW_KEY = new Object();
    private static final float PREVIEW_BREAK_PROGRESS = 0.65f;

    private final WawlaExtensions wawlaExtensions;

    /** The block state or entity the current content was built from, or {@link #PREVIEW_KEY}. */
    private Object contentKey;
    private float contentHealth;
    private float contentMaxHealth;
    private String contentDisplayName = "";
    private @Nullable String contentEntityName;
    private String contentSourceName = "";
    private ItemIcon contentIcon;
    private List<String> contentSubtitles = List.of();
    private int contentHash;

    /**
     * @param wawlaExtensions the block and entity extensions whose extra lines the probe adds to its content
     */
    public MinecraftTargetProbe(WawlaExtensions wawlaExtensions) {
        this.wawlaExtensions = wawlaExtensions;
    }

    @Override
    public void hashInto(HudInputSignature signature) {
        signature.add(contentHash);
    }

    @Override
    public @Nullable Target read() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return null;
        }
        HitResult crosshairTarget = minecraft.hitResult;
        if (crosshairTarget == null || crosshairTarget.getType() == HitResult.Type.MISS) {
            return null;
        }

        if (crosshairTarget.getType() == HitResult.Type.BLOCK && crosshairTarget instanceof BlockHitResult blockHit) {
            BlockPos blockPos = blockHit.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (contentKey != blockState) {
                buildBlockContent(blockState);
            }
            float breakProgress = resolveBreakProgress(minecraft, blockPos);
            return target(breakProgress, breakProgress > 0f);
        }
        if (crosshairTarget.getType() == HitResult.Type.ENTITY && crosshairTarget instanceof EntityHitResult entityHit) {
            Entity entity = entityHit.getEntity();
            float health = entity instanceof LivingEntity livingEntity ? livingEntity.getHealth() : 0f;
            float maxHealth = entity instanceof LivingEntity livingEntity ? livingEntity.getMaxHealth() : 0f;
            // The name and extension lines are compared every frame, as the Wawla panel did before this probe cached them, so a renamed entity or new extension state rebuilds the content.
            String displayName = entity.getName().getString();
            List<String> subtitles = wawlaExtensions.entitySubtitles(entity);
            if (contentKey != entity || Float.compare(contentHealth, health) != 0 || Float.compare(contentMaxHealth, maxHealth) != 0
                    || !displayName.equals(contentDisplayName) || !subtitles.equals(contentSubtitles)) {
                buildEntityContent(entity, health, maxHealth);
            }
            return target(0f, false);
        }
        return null;
    }

    @Override
    public Target readPreview() {
        if (contentKey != PREVIEW_KEY) {
            ItemStack iconStack = new ItemStack(Items.SANDSTONE);
            setContent(PREVIEW_KEY, 0f, 0f, "Sandstone", null, "Minecraft", iconStack, List.of());
        }
        return target(PREVIEW_BREAK_PROGRESS, true);
    }

    /**
     * Builds the content for a block: its name, mod source, icon and extension lines.
     *
     * @param blockState the block state under the crosshair
     */
    private void buildBlockContent(BlockState blockState) {
        Block block = blockState.getBlock();
        Item iconItem = block.asItem();
        ItemStack iconStack = ItemIcons.iconStack(iconItem == Items.AIR ? Items.SANDSTONE : iconItem);
        setContent(blockState, 0f, 0f, block.getName().getString(), null, formatSourceName(BuiltInRegistries.BLOCK.getKey(block).getNamespace()), iconStack, wawlaExtensions.blockSubtitles(blockState));
    }

    /**
     * Builds the content for an entity: its name, type, mod source, head or spawn-egg icon and extension lines.
     *
     * @param entity    the entity under the crosshair
     * @param health    the entity's current health, which the extension lines may show
     * @param maxHealth the entity's maximum health
     */
    private void buildEntityContent(Entity entity, float health, float maxHealth) {
        ItemStack iconStack;
        if (entity instanceof Player player) {
            iconStack = new ItemStack(Items.PLAYER_HEAD);
            iconStack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        }
        else {
            Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            iconStack = BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(entityId.getNamespace(), entityId.getPath() + "_spawn_egg")).map(ItemIcons::iconStack).orElse(ItemStack.EMPTY);
        }
        setContent(entity, health, maxHealth, entity.getName().getString(), entity.getType().getDescription().getString(), formatSourceName(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace()), iconStack, wawlaExtensions.entitySubtitles(entity));
    }

    /**
     * Stores the content of a new target and its fingerprint.
     *
     * @param key         the block state, entity or preview marker the content belongs to
     * @param health      the entity's health at the time of the build
     * @param maxHealth   the entity's maximum health at the time of the build
     * @param displayName the target's name
     * @param entityName  the entity's type name, or {@code null} for a block
     * @param sourceName  the mod or game that adds the target
     * @param iconStack   the stack drawn as the icon
     * @param subtitles   the extension lines
     */
    private void setContent(Object key, float health, float maxHealth, String displayName, @Nullable String entityName, String sourceName, ItemStack iconStack, List<String> subtitles) {
        contentKey = key;
        contentHealth = health;
        contentMaxHealth = maxHealth;
        contentDisplayName = displayName;
        contentEntityName = entityName;
        contentSourceName = sourceName;
        contentIcon = ItemIcons.icon(iconStack);
        contentSubtitles = subtitles;
        contentHash = Objects.hash(displayName, entityName, sourceName, subtitles, iconStack.getCount(), ItemStack.hashItemAndComponents(iconStack));
    }

    private Target target(float breakProgress, boolean showBreakBar) {
        return new Target(contentDisplayName, contentEntityName, contentSourceName, contentIcon, breakProgress, showBreakBar, contentSubtitles);
    }

    /**
     * The mod or game that adds a block or entity, named for the Wawla line.
     *
     * @param namespace the registry namespace of the block or entity
     * @return the mod's name, or the namespace when the mod is not loaded
     */
    private static String formatSourceName(String namespace) {
        if (namespace == null || namespace.isBlank() || namespace.equals("minecraft")) {
            return "Minecraft";
        }
        return FabricLoader.getInstance().getModContainer(namespace)
                .map(modContainer -> modContainer.getMetadata().getName())
                .orElse(namespace);
    }

    /**
     * The fraction of the block at a position that the player has broken so far.
     *
     * @param minecraft the vanilla client
     * @param blockPos  the block under the crosshair
     * @return the break progress from 0 to 1, or 0 when that block is not being broken
     */
    private static float resolveBreakProgress(Minecraft minecraft, BlockPos blockPos) {
        if (minecraft.gameMode == null || !minecraft.gameMode.isDestroying()) {
            return 0f;
        }
        MultiPlayerGameModeAccess accessor = (MultiPlayerGameModeAccess) minecraft.gameMode;
        BlockPos currentBreakingPos = accessor.alumite$getCurrentBreakingPos();
        if (currentBreakingPos == null || !currentBreakingPos.equals(blockPos)) {
            return 0f;
        }
        return Math.clamp(minecraft.gameMode.getDestroyStage() / 10f, 0f, 1f);
    }
}
