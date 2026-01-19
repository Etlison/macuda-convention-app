package com.gatewaytech.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

@WebServlet("/svc/registration")
public class RegistrationServlet extends HttpServlet {

    private static final ReentrantLock LOCK = new ReentrantLock(true);

    private Path dataFile() {
        String base = System.getProperty("catalina.base");
        if (base == null || base.isBlank()) base = ".";
        return Paths.get(base, "macuda-app-data", "registrations.json");
    }

    private void ensureFile() throws IOException {
        Path f = dataFile();
        if (!Files.exists(f.getParent())) Files.createDirectories(f.getParent());
        if (!Files.exists(f)) Files.writeString(f, "[]", StandardCharsets.UTF_8, StandardOpenOption.CREATE);
    }

    private static String n(String s){ return s == null ? "" : s.trim(); }

    private boolean isAdmin(HttpServletRequest req){
        HttpSession s = req.getSession(false);
        if (s == null) return false;
        String badge = (String) s.getAttribute("badgeNumber");
        return "0101".equals(badge);
    }

    private static String esc(String s){
        if(s == null) return "";
        return s.replace("\\","\\\\")
                .replace("\"","\\\"")
                .replace("\r","")
                .replace("\n","\\n");
    }

    // Minimal JSON store/read (controlled JSON we generate)
    private List<Map<String,String>> parseArray(String json){
        List<Map<String,String>> out = new ArrayList<>();
        if(json == null) return out;
        json = json.trim();
        if(json.isEmpty() || json.equals("[]")) return out;

        int i = 0;
        while(i < json.length()){
            int o = json.indexOf('{', i);
            if(o < 0) break;
            int c = json.indexOf('}', o+1);
            if(c < 0) break;
            String obj = json.substring(o+1, c).trim();
            Map<String,String> m = new LinkedHashMap<>();

            String[] parts = obj.split("\",");
            for(String p : parts){
                String part = p.trim();
                if(part.endsWith("\"")) part = part.substring(0, part.length()-1);
                int colon = part.indexOf(':');
                if(colon < 0) continue;

                String k = part.substring(0, colon).trim().replace("\"","");
                String v = part.substring(colon+1).trim();
                if(v.startsWith("\"")) v = v.substring(1);
                v = v.replace("\\n","\n").replace("\\\"","\"").replace("\\\\","\\");
                m.put(k, v);
            }
            out.add(m);
            i = c + 1;
        }
        return out;
    }

    private String toJsonArray(List<Map<String,String>> rows){
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for(int i=0;i<rows.size();i++){
            Map<String,String> r = rows.get(i);
            if(i>0) sb.append(",");
            sb.append("{")
              .append("\"reg\":\"").append(esc(r.get("reg"))).append("\",")
              .append("\"name\":\"").append(esc(r.get("name"))).append("\",")
              .append("\"badge\":\"").append(esc(r.get("badge"))).append("\",")
              .append("\"state\":\"").append(esc(r.get("state"))).append("\",")
              .append("\"city\":\"").append(esc(r.get("city"))).append("\",")
              .append("\"donation\":\"").append(esc(r.get("donation"))).append("\",")
              .append("\"message\":\"").append(esc(r.get("message"))).append("\",")
              .append("\"created\":\"").append(esc(r.get("created"))).append("\"")
              .append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private String nextReg(List<Map<String,String>> rows){
        int max = 0;
        for(Map<String,String> r : rows){
            String reg = r.get("reg");
            if(reg == null) continue;
            int dash = reg.lastIndexOf('-');
            if(dash > 0){
                String num = reg.substring(dash+1).replaceAll("[^0-9]","");
                if(!num.isEmpty()){
                    try { max = Math.max(max, Integer.parseInt(num)); } catch(Exception ignored){}
                }
            }
        }
        return String.format("REG-%06d", max + 1);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        LOCK.lock();
        try{
            ensureFile();
            String json = Files.readString(dataFile(), StandardCharsets.UTF_8);
            List<Map<String,String>> rows = parseArray(json);

            // Hide message column unless admin
            if(!isAdmin(req)){
                for(Map<String,String> r : rows){
                    r.put("message", "");
                }
            }

            resp.getWriter().write(toJsonArray(rows));
        } finally {
            LOCK.unlock();
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        String name = n(req.getParameter("name"));
        String badge = n(req.getParameter("badge"));
        String state = n(req.getParameter("state"));
        String city = n(req.getParameter("city"));
        String donation = n(req.getParameter("donation"));
        String message = n(req.getParameter("message"));

        if(name.isEmpty() || badge.isEmpty() || state.isEmpty() || city.isEmpty()){
            resp.getWriter().write("{\"ok\":false,\"message\":\"Name, Badge#, State, and City are required.\"}");
            return;
        }

        LOCK.lock();
        try{
            ensureFile();
            String json = Files.readString(dataFile(), StandardCharsets.UTF_8);
            List<Map<String,String>> rows = parseArray(json);

            Map<String,String> rec = new LinkedHashMap<>();
            rec.put("reg", nextReg(rows));
            rec.put("name", name);
            rec.put("badge", badge);
            rec.put("state", state);
            rec.put("city", city);
            rec.put("donation", donation);
            rec.put("message", message);
            rec.put("created", LocalDateTime.now().toString());

            rows.add(rec);
            Files.writeString(dataFile(), toJsonArray(rows), StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);

            resp.getWriter().write("{\"ok\":true,\"message\":\"Saved\",\"reg\":\"" + esc(rec.get("reg")) + "\"}");
        } finally {
            LOCK.unlock();
        }
    }
}

