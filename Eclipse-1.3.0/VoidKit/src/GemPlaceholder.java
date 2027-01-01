package me.floppybox.voidkit;

import org.bukkit.OfflinePlayer;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;

final class GemPlaceholder extends PlaceholderExpansion {
    private final Armory shop;
    GemPlaceholder(Armory shop){this.shop=shop;}
    public String getIdentifier(){return "floppybox";}
    public String getAuthor(){return "FloppyBox";}
    public String getVersion(){return "1.3.0";}
    public boolean persist(){return true;}
    public String onRequest(OfflinePlayer p,String params){
        if(!"gems".equalsIgnoreCase(params))return null;
        return p==null?"0":shop.cached(p.getUniqueId());
    }
}
