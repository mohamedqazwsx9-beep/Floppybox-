package me.floppybox.status;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

record Report(long time,boolean online,int players,int capacity,double tps,long uptime,String version){
    Report {
        if(!Double.isFinite(tps)||!version.matches("[0-9A-Za-z._+-]{1,32}")||players<0||capacity<0||uptime<0)
            throw new IllegalArgumentException("Invalid aggregate status");
        tps=Math.clamp(tps,0,20);
    }
    String json(){
        return String.format(Locale.ROOT,
            "{\"time\":%d,\"online\":%b,\"players\":%d,\"capacity\":%d,\"tps\":%.2f,\"uptime\":%d,\"version\":\"%s\"}",
            time,online,online?players:0,capacity,online?tps:0,uptime,version);
    }
    static URI endpoint(String value){
        URI uri=URI.create(value);
        String host=uri.getHost();
        if(!"https".equals(uri.getScheme())||host==null||uri.getRawUserInfo()!=null||
            uri.getRawQuery()!=null||uri.getRawFragment()!=null||!"/heartbeat".equals(uri.getRawPath()))
            throw new IllegalArgumentException("Expected HTTPS monitor URL");
        return uri;
    }
    static String signature(String secret,String body) throws java.security.GeneralSecurityException {
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
