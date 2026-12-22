package dev.behemoon.paliers.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Reflection helpers for other mods' entities (owners, golem materials). Every failure gives null. */
public final class Reflect {

    private static final Method NONE;
    private static final Map<Class<?>, Method> OWNER = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> GOLEM = new ConcurrentHashMap<>();
    private static final String[] OWNER_METHODS = {"getOwnerUUID", "getOwnerId", "getOwnerUuid", "getOwnerID"};

    static {
        Method none = null;
        try {
            none = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException ignored) {
            // impossible
        }
        NONE = none;
    }

    private Reflect() {
    }

    /** Owner of a tamed / hired / summoned entity, or null. */
    @Nullable
    public static UUID owner(Entity entity) {
        if (entity instanceof OwnableEntity ownable) {
            try {
                UUID id = ownable.getOwnerUUID();
                if (id != null) {
                    return id;
                }
            } catch (Throwable ignored) {
                // some mods throw here
            }
            return null;
        }
        Method method = OWNER.computeIfAbsent(entity.getClass(), Reflect::findOwnerMethod);
        if (method == NONE) {
            return null;
        }
        try {
            Object value = method.invoke(entity);
            if (value instanceof UUID id) {
                return id;
            }
            if (value instanceof Optional<?> opt && opt.isPresent() && opt.get() instanceof UUID id) {
                return id;
            }
        } catch (Throwable ignored) {
            // not usable
        }
        return null;
    }

    private static Method findOwnerMethod(Class<?> cls) {
        for (String name : OWNER_METHODS) {
            try {
                Method m = cls.getMethod(name);
                Class<?> type = m.getReturnType();
                if (type == UUID.class || type == Optional.class) {
                    m.setAccessible(true);
                    return m;
                }
            } catch (Throwable ignored) {
                // try the next name
            }
        }
        return NONE;
    }

    /** Material of an Extra Golems golem ("golems:gold"...), or null. */
    @Nullable
    public static String golemMaterial(Entity entity) {
        Method method = GOLEM.computeIfAbsent(entity.getClass(), cls -> {
            try {
                Method m = cls.getMethod("getGolemId");
                m.setAccessible(true);
                return m;
            } catch (Throwable t) {
                return NONE;
            }
        });
        if (method == NONE) {
            return null;
        }
        try {
            Object value = method.invoke(entity);
            if (value instanceof Optional<?> opt) {
                value = opt.orElse(null);
            }
            if (value instanceof ResourceLocation id) {
                return id.toString();
            }
            return value == null ? null : value.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static final Map<String, Method> NUMBERS = new ConcurrentHashMap<>();

    /** A number read on a creature by one of its public methods without arguments ("getKills", "getDragonStage"), or the fallback. */
    public static int number(Entity entity, String method, int fallback) {
        Method m = NUMBERS.computeIfAbsent(entity.getClass().getName() + "#" + method, k -> {
            try {
                Method found = entity.getClass().getMethod(method);
                found.setAccessible(true);
                return Number.class.isAssignableFrom(box(found.getReturnType())) ? found : NONE;
            } catch (Throwable t) {
                return NONE;
            }
        });
        if (m == NONE) {
            return fallback;
        }
        try {
            return ((Number) m.invoke(entity)).intValue();
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static Class<?> box(Class<?> type) {
        return type == int.class ? Integer.class : type == long.class ? Long.class : type == float.class ? Float.class
                : type == double.class ? Double.class : type == short.class ? Short.class : type == byte.class ? Byte.class : type;
    }

    /** Owner, or - for a creature that does not tell - the owner written in its saved data. */
    public static boolean ownedBy(Entity entity, UUID player) {
        UUID owner = owner(entity);
        if (owner != null) {
            return owner.equals(player);
        }
        try {
            CompoundTag tag = entity.saveWithoutId(new CompoundTag());
            for (String key : tag.getAllKeys()) {
                String k = key.toLowerCase(java.util.Locale.ROOT);
                if (!k.contains("owner") && !k.contains("tamer") && !k.contains("master")) {
                    continue;
                }
                if (tag.hasUUID(key) && tag.getUUID(key).equals(player)) {
                    return true;
                }
                if (tag.get(key) instanceof StringTag text && text.getAsString().equals(player.toString())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // not saved like the others
        }
        return false;
    }
}
