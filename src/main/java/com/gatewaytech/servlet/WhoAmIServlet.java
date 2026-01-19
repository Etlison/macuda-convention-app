package com.gatewaytech.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/svc/whoami")
public class WhoAmIServlet extends HttpServlet {

    private static String esc(String s){
        if(s == null) return "";
        return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        HttpSession s = req.getSession(false);
        if(s == null || !Boolean.TRUE.equals(s.getAttribute("loggedIn"))){
            resp.getWriter().write("{\"ok\":false}");
            return;
        }

        String username = (String)s.getAttribute("username");
        String visitorName = (String)s.getAttribute("visitorName");
        String badgeNumber = (String)s.getAttribute("badgeNumber");

        resp.getWriter().write("{\"ok\":true,"
                + "\"username\":\"" + esc(username) + "\","
                + "\"visitorName\":\"" + esc(visitorName) + "\","
                + "\"badgeNumber\":\"" + esc(badgeNumber) + "\"}");
    }
}

