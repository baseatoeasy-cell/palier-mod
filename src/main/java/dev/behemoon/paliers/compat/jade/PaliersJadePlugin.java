package dev.behemoon.paliers.compat.jade;

import net.minecraft.world.entity.LivingEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade: the mob's level under its health (like AutoLeveling did), and the boss bonus.
 * Only loaded by Jade itself, so the mod still works without Jade.
 */
@WailaPlugin
public final class PaliersJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(LevelProvider.INSTANCE, LivingEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(LevelProvider.INSTANCE, LivingEntity.class);
    }
}
