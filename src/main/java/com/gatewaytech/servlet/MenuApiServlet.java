package com.gatewaytech.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@WebServlet("/svc/menu")
public class MenuApiServlet extends HttpServlet {

    private static final int POINT1_MAX_FAILS = 5;
    private static final long POINT1_LOCK_MS = 5 * 60 * 1000L; // 5 minutes
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static String esc(String s){
        if(s == null) return "";
        return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n");
    }

    private static String timestamp(){
        return "[" + LocalDateTime.now().format(TS) + "] System ready for next input.";
    }

    private static String appreciation(){
        return "Thank you Etien and the entire Gateway-Tech staff for providing clear directions.";
    }

    private static String codeRed(String reason){
        return "🚨 CODE RED ACTIVATED | Danger looms in delay | CODE 0101 🚨\\nReason: " + esc(reason);
    }

    private static boolean isLoggedIn(HttpSession s){
        return s != null && Boolean.TRUE.equals(s.getAttribute("loggedIn"));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        HttpSession s = req.getSession(false);
        if(!isLoggedIn(s)){
            resp.getWriter().write("{\"ok\":false,\"message\":\"⚠️ SECURITY ALERT: Session expired. Please login again.\",\"footer\":\"" + esc(timestamp()) + "\"}");
            return;
        }

        String action = req.getParameter("action");
        if(action == null) action = "";

        // actions:
        //  - action=choose&destination=sarjapur|marathalli|airport|point1|exit
        //  - action=point1_code&code=1002k|2002k

        if("choose".equalsIgnoreCase(action)){
            String dest = req.getParameter("destination");
            if(dest == null) dest = "";
            dest = dest.trim().toLowerCase();

            if("sarjapur".equals(dest)){
                String msg = "Please take the Green Line metro.<br/><br/>" + appreciation();
                resp.getWriter().write("{\"ok\":true,\"requireCode\":false,\"message\":\"" + esc(msg) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            if("marathalli".equals(dest)){
                String msg = "Please take the Yellow Line metro.<br/><br/>" + appreciation();
                resp.getWriter().write("{\"ok\":true,\"requireCode\":false,\"message\":\"" + esc(msg) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            if("airport".equals(dest)){
                String msg = "Please take the Red Line metro.<br/><br/>" + appreciation();
                resp.getWriter().write("{\"ok\":true,\"requireCode\":false,\"message\":\"" + esc(msg) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            if("point1".equals(dest)){
                long lockedUntil = (long) s.getAttribute("point1LockedUntil");
                if(lockedUntil > System.currentTimeMillis()){
                    long sec = Math.max(1, (lockedUntil - System.currentTimeMillis()) / 1000);
                    resp.getWriter().write("{\"ok\":false,\"requireCode\":true,\"message\":\"Point1 locked due to repeated wrong codes. Try again in " + sec + " seconds.\",\"footer\":\"" + esc(timestamp()) + "\"}");
                    return;
                }

                s.setAttribute("awaitingPoint1Code", true);

                String msg = "🔒 <b>HIGH SECURITY ZONE</b> 🔒<br/>"
                        + "Please remain still. Security activated.<br/>"
                        + "Secret Service validating identity...<br/><br/>"
                        + "Enter White House clearance code (1002k / 2002k).";

                resp.getWriter().write("{\"ok\":true,\"requireCode\":true,\"message\":\"" + esc(msg) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            if("exit".equals(dest) || "quit".equals(dest)){
                s.invalidate();
                resp.getWriter().write("{\"ok\":true,\"requireCode\":false,\"message\":\"Exiting system. Stay safe.\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            resp.getWriter().write("{\"ok\":false,\"requireCode\":false,\"message\":\"" + esc(codeRed("Invalid input: " + dest)) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
            return;
        }

        if("point1_code".equalsIgnoreCase(action)){
            Boolean awaiting = (Boolean) s.getAttribute("awaitingPoint1Code");
            if(awaiting == null || !awaiting){
                resp.getWriter().write("{\"ok\":false,\"requireCode\":false,\"message\":\"" + esc(codeRed("Invalid input: submit_code")) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            long lockedUntil = (long) s.getAttribute("point1LockedUntil");
            if(lockedUntil > System.currentTimeMillis()){
                long sec = Math.max(1, (lockedUntil - System.currentTimeMillis()) / 1000);
                resp.getWriter().write("{\"ok\":false,\"requireCode\":true,\"message\":\"Point1 locked due to repeated wrong codes. Try again in " + sec + " seconds.\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            String code = req.getParameter("code");
            if(code == null) code = "";
            code = code.trim().toLowerCase();

            if("1002k".equals(code)){
                s.setAttribute("awaitingPoint1Code", false);
                s.setAttribute("point1Fails", 0);
                String msg = "✅ <b>LOW PROFILE CLEARANCE GRANTED</b>";
                resp.getWriter().write("{\"ok\":true,\"requireCode\":false,\"message\":\"" + esc(msg) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            if("2002k".equals(code)){
                s.setAttribute("awaitingPoint1Code", false);
                s.setAttribute("point1Fails", 0);
                String msg = "✅ <b>HIGH PROFILE CLEARANCE GRANTED</b>";
                resp.getWriter().write("{\"ok\":true,\"requireCode\":false,\"message\":\"" + esc(msg) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            int fails = (int) s.getAttribute("point1Fails");
            fails++;
            s.setAttribute("point1Fails", fails);

            if(fails >= POINT1_MAX_FAILS){
                long until = System.currentTimeMillis() + POINT1_LOCK_MS;
                s.setAttribute("point1LockedUntil", until);
                s.setAttribute("awaitingPoint1Code", false);
                resp.getWriter().write("{\"ok\":false,\"requireCode\":true,\"message\":\"Too many wrong codes. Point1 locked for 5 minutes.\",\"footer\":\"" + esc(timestamp()) + "\"}");
                return;
            }

            resp.getWriter().write("{\"ok\":false,\"requireCode\":true,\"message\":\"" + esc(codeRed("Invalid White House clearance code")) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
            return;
        }

        resp.getWriter().write("{\"ok\":false,\"message\":\"" + esc(codeRed("Invalid request")) + "\",\"footer\":\"" + esc(timestamp()) + "\"}");
    }
}

