// 
// Decompiled by Procyon v0.5.36
// 

package ch.swissii.brandnetz.brandiwarp.main;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;
import java.util.List;

public class IconMenu implements Listener
{
    private String name;
    private int size;
    private OptionClickEventHandler handler;
    private Plugin plugin;
    private String[] optionNames;
    private ItemStack[] optionIcons;
    
    public IconMenu(final String name, final int size, final OptionClickEventHandler handler, final Plugin plugin) {
        this.name = name;
        this.size = size;
        this.handler = handler;
        this.plugin = plugin;
        this.optionNames = new String[size];
        this.optionIcons = new ItemStack[size];
        plugin.getServer().getPluginManager().registerEvents((Listener)this, plugin);
    }
    
    public IconMenu setOption(final int position, final ItemStack icon, final String name, final String... info) {
        this.optionNames[position] = name;
        this.optionIcons[position] = this.setItemNameAndLore(icon, name, info);
        return this;
    }
    
    public void open(final Player player) {
        final Inventory inventory = Bukkit.createInventory((InventoryHolder)player, this.size, this.name);
        for (int i = 0; i < this.optionIcons.length; ++i) {
            if (this.optionIcons[i] != null) {
                inventory.setItem(i, this.optionIcons[i]);
            }
        }
        player.openInventory(inventory);
    }
    
    public void destroy() {
        HandlerList.unregisterAll((Listener)this);
        this.handler = null;
        this.plugin = null;
        this.optionNames = null;
        this.optionIcons = null;
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    void onInventoryClose(final InventoryCloseEvent event) {
        if (event.getInventory().getType().equals((Object)this.name)) {
            this.destroy();
        }
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    void onInventoryClose(final PlayerDeathEvent event) {
        if (event.getEntity().getOpenInventory().getTitle().equals(this.name)) {
            this.destroy();
        }
    }
    
    @EventHandler(priority = EventPriority.MONITOR)
    void onInventoryClick(final InventoryClickEvent event) {
        if (event.getInventory().getType().equals((Object)this.name)) {
            event.setCancelled(true);
            final int slot = event.getRawSlot();
            if (slot >= 0 && slot < this.size && this.optionNames[slot] != null) {
                final ItemStack item = event.getInventory().getItem(slot);
                final ItemMeta im = item.getItemMeta();
                String owner = null;
                boolean isPublic = false;
                for (final String iml : im.getLore()) {
                    if (iml.toLowerCase().contains("owner")) {
                        final String uh = iml.split(":")[1].replace(" ", "");
                        owner = Utils.removeChar(uh);
                    }
                    else {
                        if (!iml.toLowerCase().contains("owner")) {
                            continue;
                        }
                        final String uh = iml.split(":")[1].replace(" ", "");
                        if (!uh.toLowerCase().contains("public")) {
                            continue;
                        }
                        isPublic = true;
                    }
                }
                final OptionClickEvent e = new OptionClickEvent((Player)event.getWhoClicked(), slot, this.optionNames[slot], isPublic, owner);
                this.handler.onOptionClick(e);
                if (e.willClose()) {
                    final Player p = (Player)event.getWhoClicked();
                    p.closeInventory();
                }
                if (e.willDestroy()) {
                    this.destroy();
                }
            }
        }
    }
    
    private ItemStack setItemNameAndLore(final ItemStack item, final String name, final String[] lore) {
        final ItemMeta im = item.getItemMeta();
        im.setDisplayName(name);
        im.setLore((List)Arrays.asList(lore));
        item.setItemMeta(im);
        return item;
    }
    
    public class OptionClickEvent
    {
        private Player player;
        private int position;
        private String name;
        private boolean close;
        private boolean destroy;
        private boolean isPublic;
        private String wowner;
        
        public OptionClickEvent(final Player player, final int position, final String name, final boolean isPublic, final String wowner) {
            this.player = player;
            this.position = position;
            this.name = name;
            this.close = true;
            this.destroy = false;
            this.isPublic = isPublic;
            this.wowner = wowner;
        }
        
        public boolean isPublic() {
            return this.isPublic;
        }
        
        public String WaOwner() {
            return this.wowner;
        }
        
        public Player getPlayer() {
            return this.player;
        }
        
        public int getPosition() {
            return this.position;
        }
        
        public String getName() {
            return this.name;
        }
        
        public boolean willClose() {
            return this.close;
        }
        
        public boolean willDestroy() {
            return this.destroy;
        }
        
        public void setWillClose(final boolean close) {
            this.close = close;
        }
        
        public void setWillDestroy(final boolean destroy) {
            this.destroy = destroy;
        }
    }
    
    public interface OptionClickEventHandler
    {
        void onOptionClick(final OptionClickEvent p0);
    }
}
