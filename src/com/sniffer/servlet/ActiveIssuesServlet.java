package com.sniffer.servlet;

import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.model.ActiveIssue;
import com.sniffer.service.StateDashboardService;

@WebServlet("/api/active-issues")
public class ActiveIssuesServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private StateDashboardService dashboardService;
    private ObjectMapper mapper;
    @Override
    public void init() throws ServletException {
        dashboardService = new StateDashboardService();
        mapper = new ObjectMapper();
    }
    @Override
    protected void doGet( HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            List<ActiveIssue> issues = dashboardService.getActiveIssues();
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            /*
             * Always return the latest state.
             */
            response.setHeader("Cache-Control","no-store, no-cache, must-revalidate");
            response.setHeader("Pragma","no-cache");
            response.setDateHeader("Expires",0);
            mapper.writerWithDefaultPrettyPrinter().writeValue(response.getWriter(),issues);
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\":"+ "\"Unable to load active issues\"}");
        }
    }
}