package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.data.PaliersData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.StemGrownBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.6.0 - ripe crops harvested, every mod together: broken by hand, picked with a right click (berries, "harvest and
 * replant" mods) or mown over an area (scythes, sickles). The ripe crops around the one touched are looked at before and
 * two ticks after: each one that is no longer ripe was harvested. Farms run by machines do not count.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class Harvest {

    private static final int REACH = 5;
    /** Crops being looked at, so that one crop is never counted twice. */
    private static final Set<String> WATCHED = new HashSet<>();
    private static final Map<Block, Property<?>> AGES = new ConcurrentHashMap<>();
    private static final Set<Block> NO_AGE = ConcurrentHashMap.newKeySet();

    private Harvest() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            look(player, event.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            look(player, event.getPos());
        }
    }

    private static void look(ServerPlayer player, BlockPos pos) {
        if (player instanceof FakePlayer || player.isCreative() || player.isSpectator() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!asked()) {
            return;
        }
        BlockPos center = ripe(level, pos) ? pos : ripe(level, pos.above()) ? pos.above() : null;
        if (center == null) {
            return;
        }
        String dim = level.dimension().location().toString();
        List<BlockPos> around = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        // the soil and the crop of a field a step higher or lower: three layers
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-REACH, -1, -REACH), center.offset(REACH, 1, REACH))) {
            if (level.isLoaded(p) && ripe(level, p)) {
                String key = dim + "@" + p.asLong();
                if (WATCHED.add(key)) {
                    around.add(p.immutable());
                    keys.add(key);
                }
            }
        }
        if (around.isEmpty()) {
            return;
        }
        UUID id = player.getUUID();
        Scheduler.later(2, () -> {
            keys.forEach(WATCHED::remove);
            int harvested = 0;
            for (BlockPos p : around) {
                if (level.isLoaded(p) && !ripe(level, p)) {
                    harvested++;
                }
            }
            if (harvested > 0) {
                count(level, id, harvested);
            }
        });
    }

    private static boolean asked() {
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type == Cond.Type.HARVESTED) {
                return true;
            }
        }
        return false;
    }

    private static void count(ServerLevel level, UUID player, int harvested) {
        PaliersData data = PaliersData.get(level.getServer());
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type == Cond.Type.HARVESTED) {
                data.of(player).add(c.id, harvested);
            }
        }
        data.setDirty();
    }

    /** A crop ready to be harvested: crops, warts, cocoa and berries at their last age, melons and pumpkins on their stem. */
    static boolean ripe(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        Block block = state.getBlock();
        try {
            if (block instanceof CropBlock crop) {
                return crop.isMaxAge(state);
            }
            if (block instanceof StemGrownBlock) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockState stem = level.getBlockState(pos.relative(d));
                    if (stem.getBlock() instanceof AttachedStemBlock && stem.getValue(HorizontalDirectionalBlock.FACING) == d.getOpposite()) {
                        return true;
                    }
                }
                return false;
            }
            if (block instanceof StemBlock || block instanceof AttachedStemBlock) {
                return false;
            }
            if (block instanceof BushBlock || block instanceof CocoaBlock || state.is(BlockTags.CROPS)) {
                return atLastAge(state);
            }
        } catch (RuntimeException e) {
            return false; // a crop of another mod that does not like being asked
        }
        return false;
    }

    private static boolean atLastAge(BlockState state) {
        Block block = state.getBlock();
        if (NO_AGE.contains(block)) {
            return false;
        }
        Property<?> age = AGES.get(block);
        if (age == null) {
            for (Property<?> p : state.getProperties()) {
                if (p instanceof IntegerProperty && p.getName().equals("age") && p.getPossibleValues().size() > 1) {
                    age = p;
                    break;
                }
            }
            if (age == null) {
                NO_AGE.add(block);
                return false;
            }
            AGES.put(block, age);
        }
        int last = 0;
        IntegerProperty number = (IntegerProperty) age;
        for (int v : number.getPossibleValues()) {
            last = Math.max(last, v);
        }
        return state.getValue(number) >= last;
    }

    static void clear() {
        WATCHED.clear();
    }
}
