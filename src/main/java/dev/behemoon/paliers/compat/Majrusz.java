package dev.behemoon.paliers.compat;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.PaliersConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

/**
 * Majrusz's Progressive Difficulty: the player's game stage follows their tier, through its own command
 * (/gamestage &lt;stage&gt; &lt;player&gt;). Needs "is_per_player_difficulty_enabled": true in its config.
 */
public final class Majrusz {

    private static final String MOD_ID = "majruszsdifficulty";

    private Majrusz() {
    }

    public static void sync(ServerPlayer player, int tier) {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return;
        }
        MinecraftServer server = player.server;
        String stage = PaliersConfig.get().majruszStage(tier);
        String name = player.getGameProfile().getName();
        try {
            CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput().withPermission(4);
            server.getCommands().performPrefixedCommand(source, "gamestage " + stage + " " + name);
        } catch (Throwable t) {
            Paliers.LOGGER.warn("[Paliers] Could not set the Majrusz game stage '{}' for {}: {}", stage, name, t.toString());
        }
    }
}
