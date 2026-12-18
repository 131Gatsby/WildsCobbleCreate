package dev.wilds.graves;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client side: skin textures received with graves, as profiles the skin manager can resolve. */
public final class Skins {
    private record Entry(String value, GameProfile profile) {}

    private static final Map<UUID, Entry> BY_PLAYER = new ConcurrentHashMap<>();

    private Skins() {}

    public static void remember(UUID id, String name, String value, String signature) {
        if (id == null || value == null || value.isEmpty()) return;
        Entry old = BY_PLAYER.get(id);
        if (old != null && old.value.equals(value)) return;
        GameProfile profile = new GameProfile(id, name == null ? "" : name);
        profile.getProperties().put("textures", new Property("textures", value, signature == null || signature.isEmpty() ? null : signature));
        BY_PLAYER.put(id, new Entry(value, profile));
    }

    public static GameProfile profile(UUID id) {
        Entry e = BY_PLAYER.get(id);
        return e == null ? null : e.profile;
    }
}
