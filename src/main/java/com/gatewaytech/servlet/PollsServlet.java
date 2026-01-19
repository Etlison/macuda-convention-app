package com.gatewaytech.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

@WebServlet("/svc/polls")
public class PollsServlet extends HttpServlet {

    private static final ReentrantLock LOCK = new ReentrantLock(true);

    private Path dataFile() {
        String base = System.getProperty("catalina.base");
        if (base == null || base.isBlank()) base = ".";
        return Paths.get(base, "macuda-app-data", "polls.json");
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
              .append("\"id\":\"").append(esc(r.get("id"))).append("\",")
              .append("\"member\":\"").append(esc(r.get("member"))).append("\",")
              .append("\"badge\":\"").append(esc(r.get("badge"))).append("\",")
              .append("\"q1\":\"").append(esc(r.get("q1"))).append("\",")
              .append("\"q2\":\"").append(esc(r.get("q2"))).append("\",")
              .append("\"q3\":\"").append(esc(r.get("q3"))).append("\",")
              .append("\"q4\":\"").append(esc(r.get("q4"))).append("\",")
              .append("\"q5\":\"").append(esc(r.get("q5"))).append("\",")
              .append("\"q6\":\"").append(esc(r.get("q6"))).append("\",")
              .append("\"q7\":\"").append(esc(r.get("q7"))).append("\",")
              .append("\"q8\":\"").append(esc(r.get("q8"))).append("\",")
              .append("\"created\":\"").append(esc(r.get("created"))).append("\"")
              .append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private String nextId(List<Map<String,String>> rows){
        int max = 0;
        for(Map<String,String> r : rows){
            String id = r.get("id");
            if(id == null) continue;
            String num = id.replaceAll("[^0-9]","");
            if(!num.isEmpty()){
                try { max = Math.max(max, Integer.parseInt(num)); } catch(Exception ignored){}
            }
        }
        return String.format("POLL-%06d", max + 1);
    }

    // GET -> admin-only list
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        if(!isAdmin(req)){
            resp.getWriter().write("{\"ok\":false,\"message\":\"Admin only (badge 0101).\"}");
            return;
        }

        LOCK.lock();
        try{
            ensureFile();
            String json = Files.readString(dataFile(), StandardCharsets.UTF_8);
            resp.getWriter().write("{\"ok\":true,\"rows\":" + json + "}");
        } finally {
            LOCK.unlock();
        }
    }

    // POST -> public submit
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        String member = n(req.getParameter("member"));
        String badge  = n(req.getParameter("badge"));

        String q1 = n(req.getParameter("q1"));
        String q2 = n(req.getParameter("q2"));
        String q3 = n(req.getParameter("q3"));
        String q4 = n(req.getParameter("q4"));
        String q5 = n(req.getParameter("q5"));
        String q6 = n(req.getParameter("q6"));
        String q7 = n(req.getParameter("q7"));
        String q8 = n(req.getParameter("q8"));

        if(member.isEmpty() || badge.isEmpty()){
            resp.getWriter().write("{\"ok\":false,\"message\":\"Member name and Badge# are required.\"}");
            return;
        }

        LOCK.lock();
        try{
            ensureFile();
            String json = Files.readString(dataFile(), StandardCharsets.UTF_8);
            List<Map<String,String>> rows = parseArray(json);

            Map<String,String> rec = new LinkedHashMap<>();
            rec.put("id", nextId(rows));
            rec.put("member", member);
            rec.put("badge", badge);
            rec.put("q1", q1);
            rec.put("q2", q2);
            rec.put("q3", q3);
            rec.put("q4", q4);
            rec.put("q5", q5);
            rec.put("q6", q6);
            rec.put("q7", q7);
            rec.put("q8", q8);
            rec.put("created", LocalDateTime.now().toString());

            rows.add(rec);
            Files.writeString(dataFile(), toJsonArray(rows), StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);

            resp.getWriter().write("{\"ok\":true,\"message\":\"Poll submitted\",\"id\":\"" + esc(rec.get("id")) + "\"}");
        } finally {
            LOCK.unlock();
        }
    }
}

