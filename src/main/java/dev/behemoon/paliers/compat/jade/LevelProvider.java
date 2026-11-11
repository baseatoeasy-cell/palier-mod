package dev.behemoon.paliers.compat.jade;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.logic.MobLevels;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
    private static final String RES = "paliersRes";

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
        float res = tags.getFloat(MobLevels.TAG_RESISTANCE);
        if (res > 0) {
            data.putInt(RES, Math.round(res * 100.0F));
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
        int res = server.contains(RES) ? server.getInt(RES)
                : Math.round(entity.getPersistentData().getFloat(MobLevels.TAG_RESISTANCE) * 100.0F);
        if (level > 0) {
            MutableComponent line = Component.translatable("paliers.jade.level", level)
                    .withStyle(s -> s.withColor(TextColor.fromRgb(color)));
            if (res > 0) {
                line.append(Component.literal("  \u2022  ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable("paliers.jade.resistance", res).withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(line);
        }
        if (server.contains(BOSS)) {
            int bonus = server.getInt(BOSS);
            TextColor bossColor = bonus > 0 ? TextColor.fromRgb(color) : TextColor.fromLegacyFormat(ChatFormatting.GRAY);
            MutableComponent line = Component.translatable(bonus > 0 ? "paliers.jade.boss" : "paliers.jade.boss_plain", bonus)
                    .withStyle(s -> s.withColor(bossColor));
            if (res > 0) {
                line.append(Component.literal("  \u2022  ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable("paliers.jade.resistance", res).withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(line);
        }
    }
}
