package com.gatewaytech.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@WebServlet("/api/route")
public class RouteApiServlet extends HttpServlet {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static String now() { return LocalDateTime.now().format(TS); }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private static void writeJson(HttpServletResponse resp, String json) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.getWriter().write(json);
    }

    private static String appreciation() {
        return "Thank you for checking in. Please follow the directions provided.";
    }

    private static String alert(String reason) {
        // SAFE: no government/law-enforcement claims
        return "⚠️ SECURITY ALERT: " + reason;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        HttpSession session = req.getSession(true);

        String action = p(req, "action");
        String token  = p(req, "token");

        boolean ok = true;
        boolean requireCode = false;
        String message;
        String footer = "[" + now() + "] Ready for next input.";

        if ("login".equals(action)) {
            String name = p(req, "name");
            String id   = p(req, "id");

            if (name.isEmpty() || id.isEmpty()) {
                ok = false;
                message = alert("Please enter Name and Phone/ID to login.");
            } else {
                String newToken = UUID.randomUUID().toString();
                session.setAttribute("token", newToken);
                session.setAttribute("awaitingCode", false);

                message = "✅ Logged in as <b>" + escHtml(name) + "</b>.<br/>"
                        + "Now choose a destination to get directions.";
                writeJson(resp, "{"
                        + "\"ok\":true,"
                        + "\"token\":\"" + esc(newToken) + "\","
                        + "\"requireCode\":false,"
                        + "\"message\":\"" + esc(message) + "\","
                        + "\"footer\":\"" + esc(footer) + "\""
                        + "}");
                return;
            }

        } else if ("choose".equals(action)) {
            if (!tokenMatches(session, token)) {
                ok = false;
                message = alert("Session expired. Please login again.");
            } else {
                String dest = p(req, "destination").toLowerCase();

                if ("sarjapur".equals(dest)) {
                    message = "Route: Take the <b>Green Line</b> metro.<br/><br/>" + appreciation();
                } else if ("marathalli".equals(dest)) {
                    message = "Route: Take the <b>Yellow Line</b> metro.<br/><br/>" + appreciation();
                } else if ("airport".equals(dest)) {
                    message = "Route: Take the <b>Red Line</b> metro.<br/><br/>" + appreciation();
                } else if ("point1".equals(dest)) {
                    session.setAttribute("awaitingCode", true);
                    requireCode = true;
                    message = "🔒 Restricted Zone: Please enter the access code to continue.";
                } else if ("exit".equals(dest)) {
                    session.invalidate();
                    message = "You have exited the system. Stay safe.";
                } else {
                    ok = false;
                    message = alert("Invalid destination selection.");
                }
            }

        } else if ("code".equals(action)) {
            if (!tokenMatches(session, token)) {
                ok = false;
                message = alert("Session expired. Please login again.");
            } else {
                boolean awaiting = Boolean.TRUE.equals(session.getAttribute("awaitingCode"));
                String code = p(req, "code").toLowerCase();

                if (!awaiting) {
                    ok = false;
                    message = alert("No restricted access requested. Choose 'Restricted Zone' first.");
                } else if ("1002k".equals(code)) {
                    session.setAttribute("awaitingCode", false);
                    message = "✅ Access granted (Low Profile). Proceed to the restricted zone.";
                } else if ("2002k".equals(code)) {
                    session.setAttribute("awaitingCode", false);
                    message = "✅ Access granted (High Profile). Proceed to the restricted zone.";
                } else {
                    ok = false;
                    message = alert("Invalid access code.");
                }
            }

        } else {
            ok = false;
            message = alert("Unknown action.");
        }

        writeJson(resp, "{"
                + "\"ok\":" + ok + ","
                + "\"token\":\"" + esc(tokenOrSession(session)) + "\","
                + "\"requireCode\":" + requireCode + ","
                + "\"message\":\"" + esc(message) + "\","
                + "\"footer\":\"" + esc(footer) + "\""
                + "}");
    }

    private static String p(HttpServletRequest req, String key) {
        String v = req.getParameter(key);
        return v == null ? "" : v.trim();
    }

    private static boolean tokenMatches(HttpSession session, String token) {
        Object t = session.getAttribute("token");
        return t != null && token != null && token.equals(t.toString());
    }

    private static String tokenOrSession(HttpSession session) {
        Object t = session.getAttribute("token");
        return t == null ? "" : t.toString();
    }

    private static String escHtml(String s) {
        return s == null ? "" : s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }
}

