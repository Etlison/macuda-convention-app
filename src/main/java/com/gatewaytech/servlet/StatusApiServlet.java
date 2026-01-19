package com.gatewaytech.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/status")
public class StatusApiServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 🔴 Reset response to avoid inherited/default encodings
        response.reset();

        // 🔴 Force UTF-8 explicitly
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");

        response.getWriter().write("""
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <title>Secure Check-in</title>
            </head>
            <body>
                <h1>✅ Secure Check-in Application</h1>
                <p>Status: Application deployed successfully.</p>

                <ul>
                    <li><a href="/secure-checkin/run">Run Python Script</a></li>
                    <li><a href="/secure-checkin/api/status">API Status</a></li>
                </ul>
            </body>
            </html>
        """);
    }
}

