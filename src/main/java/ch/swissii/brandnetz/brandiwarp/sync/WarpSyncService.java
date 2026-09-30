package ch.swissii.brandnetz.brandiwarp.sync;

import ch.swissii.brandnetz.brandicore.external.web.BrandiCoreHttpApi;
import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.Warps;
import ch.swissii.brandnetz.brandiwarp.mysql.DatabaseConnection;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Haelt die Panel-Projektion (brandiwarp.warps) synchron zur lokalen, autoritativen Warp-Tabelle dieses
 * Servers - dasselbe Projection+Outbox-Muster wie BrandiLands LandSyncService, aber ohne Flags/Attrs/
 * Members/lokale-DAT-Logik (eine Warp ist eine einzelne flache Zeile). Das Plugin bleibt die einzige
 * Quelle der Wahrheit; das Panel schlaegt Aenderungen nur ueber die Change-Feed-Outbox vor.
 */
public final class WarpSyncService {
    private static final String BASE_URL = "https://minecraft.brandnetz.eu";

    private final BrandiWarp plugin;
    private final DatabaseConnection db;
    private final WarpDataFileStore fileStore;
    private final ObjectMapper om = new ObjectMapper();
    private final Set<Integer> dirty = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean pushing = new AtomicBoolean(), polling = new AtomicBoolean(), fullRunning = new AtomicBoolean();
    private final AtomicBoolean initialSnapshotDone = new AtomicBoolean();

    public WarpSyncService(BrandiWarp plugin, DatabaseConnection db) {
        this.plugin = plugin;
        this.db = db;
        this.fileStore = new WarpDataFileStore(plugin);
    }

    public void start() {
        db.setChangeHook(dirty::add);
        db.setDeleteHook(fileStore::delete);
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::pushDirty, 40L, 40L);             // alle 2s
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::pollChanges, 100L, 100L);         // alle 5s
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::fullSync, 20L * 25, 20L * 300);   // Start + alle 5min
    }

    private final Map<String, Long> warned = new ConcurrentHashMap<>();
    private void warn(String msg) {
        String key = msg.length() > 80 ? msg.substring(0, 80) : msg; long now = System.currentTimeMillis();
        Long last = warned.get(key); if (last != null && now - last < 60_000) return;
        warned.put(key, now); plugin.getLogger().warning("[WarpSync] " + msg);
    }

    private BrandiCoreHttpApi api() { return Bukkit.getServicesManager().load(BrandiCoreHttpApi.class); }

    private CompletableFuture<String> post(String path, Object body) {
        BrandiCoreHttpApi api = api();
        if (api == null) return CompletableFuture.failedFuture(new IllegalStateException("BrandiCore HTTP API unavailable"));
        try {
            return api.post(BASE_URL, path, om.writeValueAsString(body), java.time.Duration.ofSeconds(30)).orTimeout(35, TimeUnit.SECONDS);
        } catch (Exception e) { return CompletableFuture.failedFuture(e); }
    }

    private Map<String, Object> toJson(Warps w) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", w.getId()); m.put("warpName", w.getWarpName()); m.put("status", w.getStatus());
        m.put("playerUUID", w.getPlayerUUID()); m.put("player_name", w.getPlayerName());
        m.put("X", w.getLocation()[0]); m.put("Y", w.getLocation()[1]); m.put("Z", w.getLocation()[2]);
        m.put("YAW", w.getLocation()[3]); m.put("PITCH", w.getLocation()[4]); m.put("world", w.getWorld());
        m.put("public", w.isPublic()); m.put("welcome_text", w.getWelcomeText());
        m.put("particle_enabled", w.isParticleEnabled()); m.put("particle_effect", w.getParticleEffect());
        m.put("hologram_enabled", w.isHologramEnabled()); m.put("hologram_lines", w.getHologramLines());
        m.put("revision", w.getRevision());
        m.put("uses", w.getUses()); m.put("last_used_at", w.getLastUsedAt());
        return m;
    }

    // ------------------------------------------------------------------ Minecraft -> Panel

    private void pushDirty() {
        if (dirty.isEmpty() || fullRunning.get() || !pushing.compareAndSet(false, true)) return;
        List<Integer> ids = new ArrayList<>(); for (Integer id : dirty) { ids.add(id); if (ids.size() >= 25) break; }
        dirty.removeAll(ids);
        try {
            List<Map<String, Object>> warps = new ArrayList<>();
            for (Warps w : db.loadForSync(ids)) { fileStore.write(w); warps.add(toJson(w)); }
            Map<String, Object> body = new LinkedHashMap<>(); body.put("full", false); body.put("warps", warps);
            post("/api/brandiwarp/v1/warps/snapshot", body).whenComplete((r, e) -> { if (e != null) dirty.addAll(ids); pushing.set(false); });
        } catch (Throwable t) { dirty.addAll(ids); pushing.set(false); }
    }

    private void fullSync() {
        if (initialSnapshotDone.get() || !fullRunning.compareAndSet(false, true)) return;
        if (pushing.get()) { fullRunning.set(false); return; }
        try {
            List<Warps> all = db.loadAllForSync();
            for (Warps w : all) fileStore.write(w);
            String run = UUID.randomUUID().toString();
            int total = all.size(), batch = 25, sent = 0;
            boolean pushFailed = false;
            do {
                int rangeEnd = Math.min(total, sent + batch);
                List<Map<String, Object>> warps = new ArrayList<>();
                for (int i = sent; i < rangeEnd; i++) warps.add(toJson(all.get(i)));
                sent = rangeEnd;
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("full", true); body.put("run_id", run); body.put("complete", sent >= total); body.put("warps", warps);
                try {
                    post("/api/brandiwarp/v1/warps/snapshot", body).get(30, TimeUnit.SECONDS);
                } catch (Throwable t) { pushFailed = true; warn("full sync fehlgeschlagen: " + t); }
            } while (sent < total);
            if (!pushFailed) initialSnapshotDone.set(true);
        } catch (Throwable t) { warn("full sync abgebrochen (naechster Versuch in 5min): " + t); } finally { fullRunning.set(false); }
    }

    // ------------------------------------------------------------------ Panel -> Minecraft

    private void pollChanges() {
        if (!polling.compareAndSet(false, true)) return;
        try {
            BrandiCoreHttpApi api = api(); if (api == null) return;
            String json = api.get(BASE_URL, "/api/brandiwarp/v1/changes?limit=50").orTimeout(10, TimeUnit.SECONDS).get(12, TimeUnit.SECONDS);
            if (json == null || json.isEmpty()) return;
            JsonNode events = om.readTree(json).path("data").path("events");
            if (!events.isArray() || events.isEmpty()) return;
            List<Map<String, Object>> results = new ArrayList<>();
            for (JsonNode ev : events) results.add(apply(ev));
            Map<String, Object> body = new LinkedHashMap<>(); body.put("results", results);
            post("/api/brandiwarp/v1/changes/ack", body).get(12, TimeUnit.SECONDS);
        } catch (Throwable t) { warn("change poll fehlgeschlagen: " + t); } finally { polling.set(false); }
    }

    private Map<String, Object> result(String eventId, String status, long revision, String error) {
        Map<String, Object> r = new LinkedHashMap<>(); r.put("event_id", eventId); r.put("status", status); r.put("revision", revision); if (error != null) r.put("error", error); return r;
    }

    private Map<String, Object> apply(JsonNode ev) {
        String eventId = ev.path("event_id").asText(); int id = ev.path("warp_id").asInt(); String op = ev.path("operation").asText(); JsonNode pl = ev.path("payload");
        try {
            if (db.wasEventApplied(eventId)) return result(eventId, "APPLIED", db.getRevision(id), null);   // Redelivery nach verlorenem Ack
            long current = db.getRevision(id);
            if (current < 0) return result(eventId, "FAILED", -1, "warp_not_found");
            if (ev.hasNonNull("expected_revision") && current != ev.path("expected_revision").asLong()) return result(eventId, "CONFLICT", current, "revision_conflict");
            long newRevision;
            switch (op) {
                case "UPDATE":
                    newRevision = db.applyUpdate(id, pl.path("warpName").asText(), pl.path("public").asBoolean(false), pl.hasNonNull("welcome_text") ? pl.path("welcome_text").asText() : null,
                            pl.path("particle_enabled").asBoolean(false), pl.hasNonNull("particle_effect") ? pl.path("particle_effect").asText() : null,
                            pl.path("hologram_enabled").asBoolean(false), pl.has("hologram_lines") ? pl.path("hologram_lines").toString() : null);
                    break;
                case "APPROVE": newRevision = db.applyStatus(id, "-1"); break;
                case "LOCK": newRevision = db.applyStatus(id, "999999"); break;
                case "DELETE":
                    boolean ok = db.applyDelete(id);
                    db.markEventApplied(eventId);
                    return result(eventId, ok ? "APPLIED" : "FAILED", 0, ok ? null : "delete_failed");
                default: return result(eventId, "FAILED", current, "unknown_operation");
            }
            if (newRevision < 0) return result(eventId, "FAILED", current, "apply_failed");
            db.markEventApplied(eventId);
            List<Warps> fresh = db.loadForSync(java.util.List.of(id));
            if (!fresh.isEmpty()) fileStore.write(fresh.get(0));
            return result(eventId, "APPLIED", newRevision, null);
        } catch (Throwable t) { return result(eventId, "FAILED", -1, t.getClass().getSimpleName()); }
    }
}
