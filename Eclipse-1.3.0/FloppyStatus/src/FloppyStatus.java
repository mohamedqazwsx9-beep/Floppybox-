package me.floppybox.status;

import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.http.*;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.*;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.plugin.java.JavaPlugin;

public final class FloppyStatus extends JavaPlugin {
    private URI target;
    private String secret;
    private HttpClient client;
    private ExecutorService sender;
    private volatile long lastSuccess;
    private volatile int failures;
    private long lastTime;
    private Report snapshot(boolean online){
        // No names, UUIDs, addresses, user text or secrets in the signed body.
        lastTime=Math.max(lastTime+1,System.currentTimeMillis());
        return new Report(lastTime,online,Bukkit.getOnlinePlayers().size(),Bukkit.getMaxPlayers(),
            Bukkit.getTPS()[0],ManagementFactory.getRuntimeMXBean().getUptime()/1000,Bukkit.getMinecraftVersion());
    }
    @Override public void onEnable(){
        saveDefaultConfig();
        String url=System.getenv().getOrDefault("FLOPPY_STATUS_URL",getConfig().getString("endpoint","")).trim();
        if(url.isEmpty()){getLogger().info("Local status available. External monitor is not configured.");return;}
        try{
            target=Report.endpoint(url);
            secret=System.getenv("FLOPPY_STATUS_SECRET");
            if(secret==null)secret=Files.readString(getDataFolder().toPath().resolve("heartbeat.secret")).strip();
            if(!secret.matches("[a-f0-9]{64}"))throw new IllegalArgumentException();
        }catch(Exception invalid){
            getLogger().warning("External reporting disabled. Check HTTPS endpoint and the 64-character lowercase hex secret.");
            return;
        }
        client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER).build();
        sender=Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("Eclipse-status").factory());
        Bukkit.getScheduler().runTaskTimer(this,()->{
            Report r=snapshot(true);
            sender.execute(()->deliver(r));
        },40,400);
        getLogger().info("External monitoring enabled. First report follows in two seconds.");
    }
    private void deliver(Report report){
        try{
            String body=report.json();
            HttpRequest req=HttpRequest.newBuilder(target).timeout(Duration.ofSeconds(5))
                .header("Content-Type","application/json")
                .header("X-Eclipse-Mac",Report.signature(secret,body))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            int code=client.send(req,HttpResponse.BodyHandlers.discarding()).statusCode();
            if(code==204){
                if(lastSuccess==0||failures>0)getLogger().info("External monitor acknowledged status.");
                lastSuccess=System.currentTimeMillis();failures=0;return;
            }
            warn("HTTP "+code);
        }catch(InterruptedException stopped){Thread.currentThread().interrupt();}
        catch(Exception failure){warn("network or signing error");}
    }
    private void warn(String reason){
        if(failures++%15==0)getLogger().warning("No monitor acknowledgement ("+reason+"). Check the external service.");
    }
    @Override public boolean onCommand(CommandSender who,Command command,String alias,String[] args){
        Report s=snapshot(true);
        String state=sender==null?"local only":lastSuccess==0?"waiting for acknowledgement":
            "last acknowledged "+Math.max(0,(System.currentTimeMillis()-lastSuccess)/1000)+"s ago";
        who.sendMessage(String.format(Locale.ROOT,"Eclipse online | %d/%d players | %.2f TPS | %ds uptime | Minecraft %s | %s",
            s.players(),s.capacity(),s.tps(),s.uptime(),s.version(),state));
        return true;
    }
    @Override public void onDisable(){
        if(sender==null)return;
        // A hard stop is covered by the external deadline. Bound graceful shutdown too.
        Report end=snapshot(false);
        sender.execute(()->deliver(end));
        sender.shutdown();
        try{sender.awaitTermination(1500,TimeUnit.MILLISECONDS);}
        catch(InterruptedException ex){Thread.currentThread().interrupt();}
        finally{sender.shutdownNow();client.shutdownNow();}
    }
}
