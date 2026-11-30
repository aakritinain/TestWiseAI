package com.testwise.service;
import java.net.*;
public final class ScanScope {
    private ScanScope() {}
    public static final String DEMO="http://localhost:8080/demo-test.html";
    public static boolean allowed(String value) {
        if (DEMO.equals(value) || "http://localhost:8080/demo-missing-page-404.html".equals(value)) return true;
        try {
            URI u=URI.create(value);
            if (!"https".equalsIgnoreCase(u.getScheme()) && !"http".equalsIgnoreCase(u.getScheme())) return false;
            if (u.getHost()==null || u.getUserInfo()!=null || u.getHost().indexOf('.')<0 || u.getHost().endsWith(".local")) return false;
            if (u.getPort()!=-1 && u.getPort()!=("https".equalsIgnoreCase(u.getScheme())?443:80)) return false;
            for (InetAddress a:InetAddress.getAllByName(u.getHost())) {
                byte[] b=a.getAddress();
                if (a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||a.isSiteLocalAddress()||a.isMulticastAddress()) return false;
                if (b.length==4) { int x=b[0]&255,y=b[1]&255; if(x==0||x>=224||(x==100&&y>=64&&y<=127)||(x==198&&(y==18||y==19))) return false; }
                else if ((b[0]&0xfe)==0xfc) return false;
            }
            return true;
        } catch(Exception e){return false;}
    }
    public static boolean sameOrigin(String a,String b){try {URI x=URI.create(a),y=URI.create(b);return x.getScheme().equalsIgnoreCase(y.getScheme())&&x.getHost().equalsIgnoreCase(y.getHost())&&port(x)==port(y);}catch(Exception e){return false;}}
    private static int port(URI u){return u.getPort()!=-1?u.getPort():"https".equalsIgnoreCase(u.getScheme())?443:80;}
}
