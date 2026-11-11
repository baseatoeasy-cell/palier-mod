package dev.behemoon.paliers.compat;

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
}
