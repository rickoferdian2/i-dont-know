package com.example.domainmod.data;

import com.example.domainmod.DomainMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Penyimpanan persisten berbasis JSON di root folder world (domainmod_megumi_data.json).
 * Aman lintas mati/respawn, restart server, dan tidak bergantung pada perubahan Codec NBT.
 */
public final class MegumiSkillData {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "domainmod_megumi_data.json";

    private static SavePayload cache = new SavePayload();

    private MegumiSkillData() {}

    public static boolean isMahoragaUnlocked(PlayerEntity player) {
        return cache.unlockedPlayers.contains(player.getUuid().toString());
    }

    public static void unlockMahoraga(MinecraftServer server, PlayerEntity player) {
        cache.unlockedPlayers.add(player.getUuid().toString());
        save(server);
    }

    public static void revokeMahoraga(MinecraftServer server, PlayerEntity player) {
        cache.unlockedPlayers.remove(player.getUuid().toString());
        cache.activeShikigami.remove(player.getUuid().toString());
        save(server);
    }

    @Nullable
    public static UUID getActiveMahoragaUuid(PlayerEntity player) {
        String raw = cache.activeShikigami.get(player.getUuid().toString());
        if (raw == null || raw.isEmpty()) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static void setActiveMahoragaUuid(MinecraftServer server, PlayerEntity player, @Nullable UUID uuid) {
        if (uuid == null) {
            cache.activeShikigami.remove(player.getUuid().toString());
        } else {
            cache.activeShikigami.put(player.getUuid().toString(), uuid.toString());
        }
        save(server);
    }

    public static void load(MinecraftServer server) {
        cache = new SavePayload();
        Path file = server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file)) {
            SavePayload loaded = GSON.fromJson(reader, SavePayload.class);
            if (loaded != null) {
                if (loaded.unlockedPlayers != null) cache.unlockedPlayers = loaded.unlockedPlayers;
                if (loaded.activeShikigami != null) cache.activeShikigami = loaded.activeShikigami;
            }
        } catch (IOException e) {
            DomainMod.LOGGER.error("Gagal memuat {}", FILE_NAME, e);
        }
    }

    public static void save(MinecraftServer server) {
        Path file = server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(cache, writer);
        } catch (IOException e) {
            DomainMod.LOGGER.error("Gagal menyimpan {}", FILE_NAME, e);
        }
    }

    private static final class SavePayload {
        Set<String> unlockedPlayers = new HashSet<>();
        Map<String, String> activeShikigami = new HashMap<>();
    }
}
