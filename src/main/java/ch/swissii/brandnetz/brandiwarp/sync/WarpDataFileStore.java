package ch.swissii.brandnetz.brandiwarp.sync;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.Warps;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lokale, verschluesselte Sicherung jeder Warp als eigene Datei (analog zu BrandiLands lokaler
 * .DAT-Chunk-Projektion, aber zusaetzlich AES-GCM-verschluesselt statt Klartext-JSON) - unabhaengig von
 * MySQL lesbar, falls die Netzwerk-DB mal nicht erreichbar ist. Die MySQL-Tabelle bleibt die Laufzeit-
 * Autoritaet; diese Dateien sind ein reiner lokaler Spiegel, der bei jeder Aenderung (siehe
 * DatabaseConnection#setChangeHook) sowie beim 5-Minuten-Reconcile neu geschrieben wird.
 */
public final class WarpDataFileStore {
    private static final String KEY_FILE = ".warp_data.key";

    private final BrandiWarp plugin;
    private final Path dir;
    private final ObjectMapper om = new ObjectMapper();
    private final SecretKey key;

    public WarpDataFileStore(BrandiWarp plugin) {
        this.plugin = plugin;
        // getDataFolder() ist auf diesem Bukkit/Paper-Setup relativ - siehe BrandiBungee-Gotcha
        // (mehrfaches getParent() ohne toAbsolutePath().normalize() bricht sonst still ab).
        this.dir = plugin.getDataFolder().toPath().toAbsolutePath().normalize().resolve("warp_data");
        this.key = loadOrCreateKey();
    }

    private SecretKey loadOrCreateKey() {
        try {
            Files.createDirectories(dir);
            Path keyFile = dir.resolve(KEY_FILE);
            if (Files.exists(keyFile)) {
                byte[] raw = Base64.getDecoder().decode(Files.readString(keyFile).trim());
                return new SecretKeySpec(raw, "AES");
            }
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(256);
            SecretKey generated = kg.generateKey();
            Path tmp = dir.resolve(KEY_FILE + ".tmp");
            Files.writeString(tmp, Base64.getEncoder().encodeToString(generated.getEncoded()));
            Files.move(tmp, keyFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return generated;
        } catch (Exception e) {
            plugin.getLogger().severe("WarpDataFileStore: Schluessel konnte nicht geladen/erzeugt werden - lokale Sicherung deaktiviert: " + e.getMessage());
            return null;
        }
    }

    private String sanitize(String warpName) {
        return warpName == null ? "_" : warpName.replaceAll("[^A-Za-z0-9_-]", "_");
    }

    /** Verschluesselt und schreibt die aktuelle Warp atomar als &lt;warpName&gt;.DAT. */
    public void write(Warps w) {
        if (key == null || w == null || w.getWarpName() == null) return;
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", w.getId()); data.put("warpName", w.getWarpName()); data.put("status", w.getStatus());
            data.put("playerUUID", w.getPlayerUUID()); data.put("player_name", w.getPlayerName());
            data.put("X", w.getLocation()[0]); data.put("Y", w.getLocation()[1]); data.put("Z", w.getLocation()[2]);
            data.put("YAW", w.getLocation()[3]); data.put("PITCH", w.getLocation()[4]); data.put("world", w.getWorld());
            data.put("public", w.isPublic()); data.put("welcome_text", w.getWelcomeText());
            data.put("particle_enabled", w.isParticleEnabled()); data.put("particle_effect", w.getParticleEffect());
            data.put("hologram_enabled", w.isHologramEnabled()); data.put("hologram_lines", w.getHologramLines());
            data.put("revision", w.getRevision()); data.put("uses", w.getUses()); data.put("last_used_at", w.getLastUsedAt());
            data.put("saved_at", java.time.Instant.now().toString());
            byte[] plain = om.writeValueAsBytes(data);

            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] cipherText = cipher.doFinal(plain);

            Files.createDirectories(dir);
            Path target = dir.resolve(sanitize(w.getWarpName()) + ".DAT");
            Path tmp = dir.resolve(target.getFileName().toString() + ".tmp");
            try (OutputStream out = Files.newOutputStream(tmp)) {
                out.write(iv);
                out.write(cipherText);
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            plugin.getLogger().warning("WarpDataFileStore: Schreiben von " + w.getWarpName() + ".DAT fehlgeschlagen: " + e.getMessage());
        }
    }

    /** Entfernt die lokale Sicherung, wenn eine Warp geloescht wurde (ingame oder ueber das Panel). */
    public void delete(String warpName) {
        if (warpName == null) return;
        try {
            Files.deleteIfExists(dir.resolve(sanitize(warpName) + ".DAT"));
        } catch (Exception e) {
            plugin.getLogger().warning("WarpDataFileStore: Loeschen von " + warpName + ".DAT fehlgeschlagen: " + e.getMessage());
        }
    }
}
