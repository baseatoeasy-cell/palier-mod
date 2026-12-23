package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Paliers;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * For the author's checks only (-Dpaliers.pictures=true, never in a normal game): enters a new world, photographs the opening
 * scene, the first seconds after it, then every drawing of the quests, and quits.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class Pictures {

    private static final boolean ON = Boolean.getBoolean("paliers.pictures");
    private static final float[] TIMES = {0.8F, 2.0F, 2.9F, 4.2F, 6.5F, 8.5F};
    private static final int PER_PAGE = 6;

    private static int stage = 0;
    private static int shot = 0;
    private static long since = 0;
    private static int page = 0;
    private static List<ResourceLocation> drawings = List.of();

    private Pictures() {
    }

    private static void log(String text) {
        Paliers.LOGGER.info("[Pictures] {}", text);
    }

    private static void shoot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> log(m.getString()));
    }

    /** Joining a world while a message as big as an oversized quest book is sent: this used to forbid the world. */
    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (ON && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket(new ResourceLocation("paliers", "probe"),
                    new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(new byte[1_400_000]))));
            log("a message of 1.4 MB was sent during the login");
        }
    }

    @SubscribeEvent
    public static void onRender(TickEvent.RenderTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        switch (stage) {
            case 0 -> {
                if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                    stage = 1;
                    log("new world");
                    mc.createWorldOpenFlows().createFreshLevel("paliers_pictures",
                            new LevelSettings("paliers_pictures", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                            new WorldOptions(424242L, false, false), WorldPresets::createNormalWorldDimensions);
                }
            }
            case 1 -> {
                if (mc.screen instanceof IntroScreen) {
                    stage = 2;
                    since = now;
                    log("the scene begins");
                }
            }
            case 2 -> {
                if (!(mc.screen instanceof IntroScreen)) {
                    log("the scene lasted " + (now - since) / 1000F + " s");
                    stage = 3;
                    since = now;
                } else if (shot < TIMES.length && now - since >= TIMES[shot] * 1000F) {
                    shoot(mc, "scene_" + shot++);
                } else if (shot >= TIMES.length && mc.screen instanceof IntroScreen scene && scene.opening() > 0.35F && shot < 50) {
                    shot = 50;
                    shoot(mc, "scene_opening");
                }
            }
            case 3 -> {
                if (now - since > 2500) {
                    shoot(mc, "world");
                    drawings = new ArrayList<>();
                    for (String id : List.of("crafting_table", "diamond_pickaxe", "iron_ingot", "netherite_sword", "elytra", "enchanting_table")) {
                        drawings.add(new ResourceLocation(Paliers.MODID, "recipe/minecraft/" + id));
                    }
                    drawings.set(5, new ResourceLocation(Paliers.MODID, "title/paliers.cmd.export_start/ffc94a.png"));    // a frame name
                    mc.getResourceManager().listResources("schemas", r -> r.getNamespace().equals("behemoon") && r.getPath().endsWith(".json")).keySet().stream()
                            .sorted().forEach(r -> drawings.add(new ResourceLocation(Paliers.MODID,
                                    "schema/" + r.getPath().substring(8, r.getPath().length() - 5))));
                    log(drawings.size() + " drawings");
                    mc.setScreen(new Page());
                    stage = 4;
                    since = now;
                }
            }
            case 4 -> {
                if (now - since > (page < 1 ? 1500 : 700)) {
                    shoot(mc, String.format("drawings_%02d", page));
                    page++;
                    since = now;
                    if (page * PER_PAGE >= drawings.size() || page > 40) {
                        stage = 5;
                    }
                }
            }
            case 5 -> {                         // the search of the quest book, without the book (FTB Quests is not there)
                QuestSearchScreen search = new QuestSearchScreen(null, null, QuestSearch.entries(null));
                mc.setScreen(search);
                search.ask(SEARCHES[asked]);
                log("search '" + SEARCHES[asked] + "'");
                stage = 6;
                since = now;
            }
            case 6 -> {
                if (now - since > 900) {
                    shoot(mc, "search_" + asked);
                    since = now;
                    stage = ++asked < SEARCHES.length ? 5 : 7;
                }
            }
            case 7 -> {
                if (now - since > 2000) {
                    log("finished");
                    mc.stop();
                    stage = 8;
                }
            }
            default -> {
            }
        }
    }

    private static final String[] SEARCHES = {"", "nain", "epic", "farmers delight", "samurail dynasty"};
    private static int asked;

    private static final class Page extends Screen {

        private Page() {
            super(Component.literal("Pictures"));
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            g.fill(0, 0, width, height, 0xFF241A33);
            for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < drawings.size(); i++) {
                ResourceLocation id = drawings.get(page * PER_PAGE + i);
                int w = width / 3 - 8;
                int h = height / 2 - 18;
                int x = 4 + (i % 3) * (width / 3);
                int y = 14 + (i / 3) * (height / 2);
                g.drawString(font, id.getPath(), x, y - 10, 0xFFFFFFFF);
                Schema.draw(g, id, x, y, w, h);
            }
        }
    }
}
