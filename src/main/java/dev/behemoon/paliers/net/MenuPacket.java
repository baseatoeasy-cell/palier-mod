package dev.behemoon.paliers.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: open (or refresh) the tier menu with the player's journal. */
public final class MenuPacket {

    /** Opened with the key / command. */
    public static final int MODE_VIEW = 0;
    /** Opened at a portal because the next tier is ready. */
    public static final int MODE_READY = 1;
    /** Opened after arriving in a dimension for the first time. */
    public static final int MODE_NEW_DIMENSION = 2;
    /** Opened at the End portal: agree to enter the End. */
    public static final int MODE_END_CONSENT = 3;
    /** Opened right after reaching a new tier. */
    public static final int MODE_PROMOTED = 4;

    /** unit: lang key used to show cur/target (e.g. armor points), or "" for a plain "cur/target". */
    public record Detail(String key, String fallback, int cur, int target, boolean done, String unit) {
    }

    public record CondView(String id, String key, String fallback, int cur, int target, boolean done, boolean isFinal,
                           List<Detail> details) {
    }

    /** Stats of a tier: bonuses at the lowest / highest level of the band (ratios), boss bonuses (percent). */
    public record TierView(int tier, boolean locked, int bandMin, int bandMax, int bossBonus, List<CondView> conds,
                           float hpMin, float hpMax, float dmgMin, float dmgMax, float resMin, float resMax,
                           int bossDamage, int bossRes, int jlfCap) {
    }

    public int mode;
    public int tier;
    /** The next tier can be taken with the "I am ready" button. */
    public boolean ready;
    /** The End door is open for this player (every Maitre condition but the dragon is met). */
    public boolean doorOpen;
    public boolean endConsent;
    public int endTier;
    public String dimension = "";
    public int dimsVisited;
    public int dimsTotal;
    // numbers of the config, for the help page
    public float xpPerLevel;
    /** Just Leveling Fork is present and capped by the tiers. */
    public boolean jlf;
    /** Modded gear reserved by tier (GearGate). */
    public boolean gear;
    public float bossExtraPlayer;
    public int moonTier;
    public int bossRadius;
    public int endRadius;
    public final List<TierView> tiers = new ArrayList<>();

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(mode);
        buf.writeVarInt(tier);
        buf.writeBoolean(ready);
        buf.writeBoolean(doorOpen);
        buf.writeBoolean(endConsent);
        buf.writeVarInt(endTier);
        buf.writeUtf(dimension);
        buf.writeVarInt(dimsVisited);
        buf.writeVarInt(dimsTotal);
        buf.writeFloat(xpPerLevel);
        buf.writeBoolean(jlf);
        buf.writeBoolean(gear);
        buf.writeFloat(bossExtraPlayer);
        buf.writeVarInt(moonTier);
        buf.writeVarInt(bossRadius);
        buf.writeVarInt(endRadius);
        buf.writeVarInt(tiers.size());
        for (TierView t : tiers) {
            buf.writeVarInt(t.tier());
            buf.writeBoolean(t.locked());
            buf.writeVarInt(t.bandMin());
            buf.writeVarInt(t.bandMax());
            buf.writeVarInt(t.bossBonus());
            buf.writeFloat(t.hpMin());
            buf.writeFloat(t.hpMax());
            buf.writeFloat(t.dmgMin());
            buf.writeFloat(t.dmgMax());
            buf.writeFloat(t.resMin());
            buf.writeFloat(t.resMax());
            buf.writeVarInt(t.bossDamage());
            buf.writeVarInt(t.bossRes());
            buf.writeVarInt(t.jlfCap());
            buf.writeVarInt(t.conds().size());
            for (CondView c : t.conds()) {
                buf.writeUtf(c.id());
                buf.writeUtf(c.key());
                buf.writeUtf(c.fallback());
                buf.writeVarInt(c.cur());
                buf.writeVarInt(c.target());
                buf.writeBoolean(c.done());
                buf.writeBoolean(c.isFinal());
                buf.writeVarInt(c.details().size());
                for (Detail d : c.details()) {
                    buf.writeUtf(d.key());
                    buf.writeUtf(d.fallback());
                    buf.writeVarInt(d.cur());
                    buf.writeVarInt(d.target());
                    buf.writeBoolean(d.done());
                    buf.writeUtf(d.unit());
                }
            }
        }
    }

    public static MenuPacket decode(FriendlyByteBuf buf) {
        MenuPacket p = new MenuPacket();
        p.mode = buf.readVarInt();
        p.tier = buf.readVarInt();
        p.ready = buf.readBoolean();
        p.doorOpen = buf.readBoolean();
        p.endConsent = buf.readBoolean();
        p.endTier = buf.readVarInt();
        p.dimension = buf.readUtf();
        p.dimsVisited = buf.readVarInt();
        p.dimsTotal = buf.readVarInt();
        p.xpPerLevel = buf.readFloat();
        p.jlf = buf.readBoolean();
        p.gear = buf.readBoolean();
        p.bossExtraPlayer = buf.readFloat();
        p.moonTier = buf.readVarInt();
        p.bossRadius = buf.readVarInt();
        p.endRadius = buf.readVarInt();
        int tierCount = buf.readVarInt();
        for (int i = 0; i < tierCount; i++) {
            int tier = buf.readVarInt();
            boolean locked = buf.readBoolean();
            int bandMin = buf.readVarInt();
            int bandMax = buf.readVarInt();
            int bossBonus = buf.readVarInt();
            float hpMin = buf.readFloat();
            float hpMax = buf.readFloat();
            float dmgMin = buf.readFloat();
            float dmgMax = buf.readFloat();
            float resMin = buf.readFloat();
            float resMax = buf.readFloat();
            int bossDamage = buf.readVarInt();
            int bossRes = buf.readVarInt();
            int jlfCap = buf.readVarInt();
            int condCount = buf.readVarInt();
            List<CondView> conds = new ArrayList<>();
            for (int j = 0; j < condCount; j++) {
                String id = buf.readUtf();
                String key = buf.readUtf();
                String fallback = buf.readUtf();
                int cur = buf.readVarInt();
                int target = buf.readVarInt();
                boolean done = buf.readBoolean();
                boolean isFinal = buf.readBoolean();
                int detailCount = buf.readVarInt();
                List<Detail> details = new ArrayList<>();
                for (int k = 0; k < detailCount; k++) {
                    details.add(new Detail(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readUtf()));
                }
                conds.add(new CondView(id, key, fallback, cur, target, done, isFinal, details));
            }
            p.tiers.add(new TierView(tier, locked, bandMin, bandMax, bossBonus, conds,
                    hpMin, hpMax, dmgMin, dmgMax, resMin, resMax, bossDamage, bossRes, jlfCap));
        }
        return p;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemoon.paliers.client.ClientHooks.onMenu(this));
        ctx.get().setPacketHandled(true);
    }
}
