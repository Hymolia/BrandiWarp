// 
// Decompiled by Procyon v0.5.36
// 

package ch.swissii.brandnetz.brandiwarp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;

public class Warps
{
    private String playerUUID;
    private String warpName;
    private double[] location;
    private String world;
    private boolean isPublic;
    private String status;
    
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
}
