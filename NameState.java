package com.example.whisper;

import net.minecraft.entity.player.PlayerEntity;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;

public final class NameState {
    public static final String FORCED = "Заблудший_04";
    public static final String FORCED_2 = "Заблудший_05";

    public static volatile boolean seized;
    public static volatile boolean ended;
    public static volatile boolean ending1;
    public static volatile boolean nightSeen;
    public static volatile boolean roomBuilt;
    public static volatile boolean hutBuilt;
    public static volatile boolean introDone;
    public static volatile int roomX, roomY, roomZ; // roomY = Y пола комнаты

    public static String realName;
    public static String launcher;
    public static String rememberedName; // глобально: имя, которое «запомнили» (концовка 3)
    public static UUID localUuid;

    private static Path file;
    private static Path globalFile;

    private NameState() {}

    /** Какой ник сейчас навязан. После концовки 1 в этом мире ты уже «Заблудший_05». */
    public static String forced() { return ending1 ? FORCED_2 : FORCED; }

    public static boolean isLocal(PlayerEntity p) {
        return seized && localUuid != null && localUuid.equals(p.getUuid());
    }

    public static void load(Path configDir, String key) {
        seized = false; ended = false; ending1 = false; nightSeen = false;
        roomBuilt = false; hutBuilt = false; introDone = false;
        roomX = roomY = roomZ = 0; realName = null; launcher = null;

        Path dir = configDir.resolve("whisper");
        file = dir.resolve(key.replaceAll("[^\\w.-]", "_") + ".properties");
        globalFile = dir.resolve("_global.properties");

        Properties g = read(globalFile);
        rememberedName = g.getProperty("rememberedName");

        Properties p = read(file);
        seized = b(p, "seized"); ended = b(p, "ended"); ending1 = b(p, "ending1");
        nightSeen = b(p, "nightSeen"); roomBuilt = b(p, "roomBuilt"); hutBuilt = b(p, "hutBuilt");
        introDone = b(p, "introDone");
        roomX = i(p, "roomX"); roomY = i(p, "roomY"); roomZ = i(p, "roomZ");
        realName = p.getProperty("realName");
        launcher = p.getProperty("launcher");
    }

    public static void save() {
        if (file == null) return;
        Properties p = new Properties();
        p.setProperty("seized", String.valueOf(seized));
        p.setProperty("ended", String.valueOf(ended));
        p.setProperty("ending1", String.valueOf(ending1));
        p.setProperty("nightSeen", String.valueOf(nightSeen));
        p.setProperty("roomBuilt", String.valueOf(roomBuilt));
        p.setProperty("hutBuilt", String.valueOf(hutBuilt));
        p.setProperty("introDone", String.valueOf(introDone));
        p.setProperty("roomX", String.valueOf(roomX));
        p.setProperty("roomY", String.valueOf(roomY));
        p.setProperty("roomZ", String.valueOf(roomZ));
        if (realName != null) p.setProperty("realName", realName);
        if (launcher != null) p.setProperty("launcher", launcher);
        write(file, p);
    }

    public static void saveGlobal() {
        if (globalFile == null) return;
        Properties g = new Properties();
        if (rememberedName != null) g.setProperty("rememberedName", rememberedName);
        write(globalFile, g);
    }

    /** Полный сброс мира (после концовки 3): интро пройдёт заново. */
    public static void resetWorldFlags() {
        seized = false; ended = false; ending1 = false; nightSeen = false;
        roomBuilt = false; hutBuilt = false; introDone = false;
        realName = null;
        save();
    }

    public static void reset() { localUuid = null; file = null; globalFile = null; }

    private static boolean b(Properties p, String k) { return Boolean.parseBoolean(p.getProperty(k, "false")); }
    private static int i(Properties p, String k) {
        try { return Integer.parseInt(p.getProperty(k, "0")); } catch (NumberFormatException e) { return 0; }
    }

    private static Properties read(Path f) {
        Properties p = new Properties();
        try {
            if (f != null && Files.exists(f)) {
                try (var in = Files.newInputStream(f)) {
                    p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                }
            }
        } catch (IOException ignored) {}
        return p;
    }

    private static void write(Path f, Properties p) {
        try {
            Files.createDirectories(f.getParent());
            try (var out = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) { p.store(out, null); }
        } catch (IOException ignored) {}
    }
}
