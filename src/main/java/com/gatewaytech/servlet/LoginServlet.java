package com.gatewaytech.servlet;

import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@WebServlet("/svc/login")
public class LoginServlet extends HttpServlet {

    // ---- Rate limiting (login) ----
    private static final ConcurrentHashMap<String, Attempt> LOGIN_ATTEMPTS = new ConcurrentHashMap<>();
    private static final int MAX_FAILS = 5;
    private static final long LOCK_MS = 10 * 60 * 1000L; // 10 minutes

    private static class Attempt {
        int fails;
        long lockedUntil;
    }

    private static String ip(HttpServletRequest req){
        return req.getRemoteAddr();
    }

    private static class UserRec {
        String username;
        String password;
        String role;
    }

    private List<UserRec> loadUsers(ServletContext ctx) throws IOException {
        InputStream in = ctx.getResourceAsStream("/WEB-INF/users.json");
        if(in == null) throw new FileNotFoundException("Missing /WEB-INF/users.json");
        String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);

        List<UserRec> out = new ArrayList<>();
        String usersBlock = extractBetween(json, "\"users\"", "[", "]");
        if(usersBlock == null) return out;

        String[] objs = usersBlock.split("\\{");
        for(String part : objs){
            if(!part.contains("username")) continue;
            String obj = "{" + part;
            UserRec u = new UserRec();
            u.username = pick(obj, "username");
            u.password = pick(obj, "password");
            u.role = pick(obj, "role");
            if(u.username != null && u.password != null){
                out.add(u);
            }
        }
        return out;
    }

    private static String extractBetween(String s, String key, String open, String close){
        int k = s.indexOf(key);
        if(k < 0) return null;
        int o = s.indexOf(open, k);
        if(o < 0) return null;
        int c = s.indexOf(close, o+1);
        if(c < 0) return null;
        return s.substring(o+1, c);
    }

    private static String pick(String obj, String field){
        int i = obj.indexOf("\"" + field + "\"");
        if(i < 0) return null;
        int colon = obj.indexOf(":", i);
        if(colon < 0) return null;
        int q1 = obj.indexOf("\"", colon + 1);
        if(q1 < 0) return null;
        int q2 = obj.indexOf("\"", q1 + 1);
        if(q2 < 0) return null;
        return obj.substring(q1 + 1, q2).trim();
    }

    private static String n(String s){ return s == null ? "" : s.trim(); }

    private static String esc(String s){
        if(s == null) return "";
        return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n");
    }

    private boolean isLocked(Attempt a){
        return a != null && a.lockedUntil > System.currentTimeMillis();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        String username = n(req.getParameter("username"));
        String password = n(req.getParameter("password"));
        String visitorName = n(req.getParameter("visitorName"));
        String badgeNumber = n(req.getParameter("badgeNumber"));

        if(visitorName.isEmpty() || badgeNumber.isEmpty() || username.isEmpty() || password.isEmpty()){
            resp.getWriter().write("{\"ok\":false,\"message\":\"Missing required fields.\"}");
            return;
        }

        String key = ip(req) + "|" + username.toLowerCase();
        Attempt a = LOGIN_ATTEMPTS.get(key);
        if(isLocked(a)){
            long sec = Math.max(1, (a.lockedUntil - System.currentTimeMillis()) / 1000);
            resp.getWriter().write("{\"ok\":false,\"message\":\"Too many failed attempts. Try again in " + sec + " seconds.\"}");
            return;
        }

        List<UserRec> users = loadUsers(getServletContext());
        UserRec match = null;
        for(UserRec u : users){
            if(u.username != null && u.username.equalsIgnoreCase(username)){
                match = u;
                break;
            }
        }

        boolean ok = (match != null && match.password.equals(password));
        if(!ok){
            Attempt na = (a == null) ? new Attempt() : a;
            na.fails++;
            if(na.fails >= MAX_FAILS){
                na.lockedUntil = System.currentTimeMillis() + LOCK_MS;
            }
            LOGIN_ATTEMPTS.put(key, na);

            String msg = (na.lockedUntil > System.currentTimeMillis())
                    ? "Too many failed attempts. Locked for 10 minutes."
                    : "Invalid username or password.";
            resp.getWriter().write("{\"ok\":false,\"message\":\"" + esc(msg) + "\"}");
            return;
        }

        LOGIN_ATTEMPTS.remove(key);

        HttpSession session = req.getSession(true);
        session.setAttribute("loggedIn", true);
        session.setAttribute("username", match.username);
        session.setAttribute("role", match.role == null ? "VISITOR" : match.role);

        session.setAttribute("visitorName", visitorName);
        session.setAttribute("badgeNumber", badgeNumber);

        // security state
        session.setAttribute("awaitingPoint1Code", false);
        session.setAttribute("point1Fails", 0);
        session.setAttribute("point1LockedUntil", 0L);

        resp.getWriter().write("{\"ok\":true,\"message\":\"Login successful\"}");
    }
}

