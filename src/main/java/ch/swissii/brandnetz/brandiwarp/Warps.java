// 
// Decompiled by Procyon v0.5.36
// 

package ch.swissii.brandnetz.brandiwarp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;

public class Warps
{
    private int id;
    private String playerUUID;
    private String playerName;
    private String warpName;
    private double[] location;
    private String world;
    private boolean isPublic;
    private String status;
    private String welcomeText;
    private boolean particleEnabled;
    private String particleEffect;
    private boolean hologramEnabled;
    private String hologramLines;
    private long revision;
    private long uses;
    private Long lastUsedAt;

    public Warps() {
    }
    
    public Warps(final String string, final String warpName, final double[] loc, final String world, final boolean isPublic, final String status) {
        this.setUUID(string);
        this.setLocation(loc);
        this.setIsPublic(isPublic);
        this.setWorld(world);
        this.setWarpName(warpName);
        this.setStatus(status);
    }
    
    public String getPlayerUUID() {
        return this.playerUUID;
    }
    
    public String getWarpName() {
        return this.warpName;
    }
    
    public OfflinePlayer getPlayer() {
        return Bukkit.getOfflinePlayer(this.getPlayerUUID());
    }
    
    public double[] getLocation() {
        return this.location;
    }
    
    public String getWorld() {
        return this.world;
    }
    
    public boolean isPublic() {
        return this.isPublic;
    }
    
    public Location getInLocation() {
        return new Location(Bukkit.getWorld(this.getWorld()), this.getLocation()[0], this.getLocation()[1], this.getLocation()[2], (float)this.getLocation()[3], (float)this.getLocation()[4]);
    }
    
    public String getStatus() {
        return this.status;
    }
    
    public void setUUID(final String string) {
        this.playerUUID = string;
    }
    
    public void setWarpName(final String name) {
        this.warpName = name;
    }
    
    public void setLocation(final double[] loc) {
        this.location = loc;
    }
    
    public void setIsPublic(final boolean isPublic) {
        this.isPublic = isPublic;
    }
    
    public void setWorld(final String world) {
        this.world = world;
    }
    
    public void setStatus(final String status) {
        this.status = status;
    }

    public int getId() {
        return this.id;
    }

    public void setId(final int id) {
        this.id = id;
    }

    public String getPlayerName() {
        return this.playerName;
    }

    public void setPlayerName(final String playerName) {
        this.playerName = playerName;
    }

    public String getWelcomeText() {
        return this.welcomeText;
    }

    public void setWelcomeText(final String welcomeText) {
        this.welcomeText = welcomeText;
    }

    public boolean isParticleEnabled() {
        return this.particleEnabled;
    }

    public void setParticleEnabled(final boolean particleEnabled) {
        this.particleEnabled = particleEnabled;
    }

    public String getParticleEffect() {
        return this.particleEffect;
    }

    public void setParticleEffect(final String particleEffect) {
        this.particleEffect = particleEffect;
    }

    public boolean isHologramEnabled() {
        return this.hologramEnabled;
    }

    public void setHologramEnabled(final boolean hologramEnabled) {
        this.hologramEnabled = hologramEnabled;
    }

    public String getHologramLines() {
        return this.hologramLines;
    }

    public void setHologramLines(final String hologramLines) {
        this.hologramLines = hologramLines;
    }

    public long getRevision() {
        return this.revision;
    }

    public void setRevision(final long revision) {
        this.revision = revision;
    }

    public long getUses() {
        return this.uses;
    }

    public void setUses(final long uses) {
        this.uses = uses;
    }

    public Long getLastUsedAt() {
        return this.lastUsedAt;
    }

    public void setLastUsedAt(final Long lastUsedAt) {
        this.lastUsedAt = lastUsedAt;
    }
}
