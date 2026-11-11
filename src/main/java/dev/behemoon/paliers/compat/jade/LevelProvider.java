package dev.behemoon.paliers.compat.jade;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.logic.MobLevels;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** "Level 12" (in the tier's color) under the health in Jade's tooltip; "Boss +80%" for bosses. */
public enum LevelProvider implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = new ResourceLocation(Paliers.MODID, "level");
    private static final String LEVEL = "paliersLevel";
    private static final String TIER = "paliersTier";
    private static final String BOSS = "paliersBoss";

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    /** Server side: the level and the boss bonus are read on the real (server) entity. */
    @Override
    public void appendServerData(CompoundTag data, EntityAccessor accessor) {
        CompoundTag tags = accessor.getEntity().getPersistentData();
        int level = tags.getInt(MobLevels.TAG_LEVEL);
        if (level > 0) {
            data.putInt(LEVEL, level);
            data.putInt(TIER, tags.getInt(MobLevels.TAG_TIER));
        }
        if (tags.contains(MobLevels.TAG_BOSS_BONUS)) {
            data.putInt(BOSS, tags.getInt(MobLevels.TAG_BOSS_BONUS));
            data.putInt(TIER, tags.getInt(MobLevels.TAG_BOSS));
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        CompoundTag server = accessor.getServerData();
        Entity entity = accessor.getEntity();
        int level = server.contains(LEVEL) ? server.getInt(LEVEL) : entity.getPersistentData().getInt(MobLevels.TAG_LEVEL);
        int tier = server.contains(TIER) ? server.getInt(TIER) : entity.getPersistentData().getInt(MobLevels.TAG_TIER);
        int color = Tier.COLORS[Tier.clamp(tier)];
        if (level > 0) {
            tooltip.add(Component.translatable("paliers.jade.level", level)
                    .withStyle(s -> s.withColor(TextColor.fromRgb(color))));
        }
        if (server.contains(BOSS)) {
            int bonus = server.getInt(BOSS);
            TextColor bossColor = bonus > 0 ? TextColor.fromRgb(color) : TextColor.fromLegacyFormat(ChatFormatting.GRAY);
            tooltip.add(Component.translatable(bonus > 0 ? "paliers.jade.boss" : "paliers.jade.boss_plain", bonus)
                    .withStyle(s -> s.withColor(bossColor)));
        }
    }
}
