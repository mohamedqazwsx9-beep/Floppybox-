package me.floppybox.status;
public class ReportTest {
    public static void main(String[] args)throws Exception{
        var sample=new Report(121,false,4,50,21,99,"1.21.11");
        assert sample.json().equals("{\"time\":121,\"online\":false,\"players\":0,\"capacity\":50,\"tps\":0.00,\"uptime\":99,\"version\":\"1.21.11\"}");
        var live=new Report(122,true,4,50,20.05,100,"1.21.11");
        assert live.json().contains("\"tps\":20.00");
        assert Report.endpoint("https://example.net/heartbeat").getHost().equals("example.net");
        for(String bad:new String[]{"http://example.net/heartbeat","https://guest@example.org/heartbeat","https://discord.com/api/webhooks/example","https://example.org/heartbeat?foo"}){
            try{Report.endpoint(bad);throw new AssertionError();}catch(IllegalArgumentException ok){}
        }
        // Public test fixture only, compared with Web Crypto in the monitor tests.
        System.out.println(Report.signature("a".repeat(64),live.json()));
    }
}
