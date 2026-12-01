package com.sniffer.servlet;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.service.HistoryService;
import com.sniffer.service.HistoryService.HistoryPage;

@WebServlet("/api/history")
public class HistoryServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_PAGE_SIZE = 50;
	private HistoryService historyService;
	private ObjectMapper mapper;
	@Override
	public void init()
	throws ServletException {
		historyService = new HistoryService();
		mapper = new ObjectMapper();
	}
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
	throws ServletException,
	IOException {
		configureResponse(response);
		try {
			/*
			 * -------------------------------------
			 * PAGINATION PARAMETERS
			 * -------------------------------------
			 */
			int page = parseInteger(request.getParameter("page"), DEFAULT_PAGE);
			int pageSize = parseInteger(request.getParameter("pageSize"), DEFAULT_PAGE_SIZE);
			/*
			 * -------------------------------------
			 * DATE / TIME FILTERS
			 * -------------------------------------
			 *
			 * Expected from HTML datetime-local:
			 *
			 * 2026-11-18T08:00
			 */
			String from = cleanParameter(request.getParameter("from"));
			String to = cleanParameter(request.getParameter("to"));
			/*
			 * -------------------------------------
			 * LAB FILTER
			 * -------------------------------------
			 *
			 * Examples:
			 *
			 * LAB2
			 * LAB4
			 */
			String lab = cleanParameter(request.getParameter("lab"));
			/*
			 * -------------------------------------
			 * CHANNEL FILTER
			 * -------------------------------------
			 *
			 * Both are supported:
			 *
			 * 42
			 * CH-42
			 */
			String channel = cleanParameter(request.getParameter("channel"));
			/*
			 * -------------------------------------
			 * ISSUE FILTER
			 * -------------------------------------
			 *
			 * Examples:
			 *
			 * CONGESTED
			 * STALE_UPDATE
			 * UNKNOWN_STATE
			 * CHANNEL_MISSING
			 * PAGE_DOWN
			 */
			String issue = cleanParameter(request.getParameter("issue"));
			/*
			 * -------------------------------------
			 * QUERY MYSQL HISTORY
			 * -------------------------------------
			 */
			HistoryPage result = historyService.getHistory(page, pageSize, from, to, lab, channel, issue);
			/*
			 * -------------------------------------
			 * SUCCESS RESPONSE
			 * -------------------------------------
			 */
			response.setStatus(HttpServletResponse.SC_OK);
			mapper.writerWithDefaultPrettyPrinter().writeValue(response.getWriter(), result);
		} catch (IllegalArgumentException e) {
			/*
			 * Invalid user filter.
			 *
			 * Examples:
			 *
			 * Invalid date
			 * To earlier than From
			 */
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			writeError(response, e.getMessage());
		} catch (Exception e) {
			/*
			 * Unexpected server/database error.
			 */
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			writeError(response, "Unable to load historical events");
		}
	}
	/**
	 * Standard response headers.
	 */
	private void configureResponse(HttpServletResponse response) {
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		/*
		 * History can change whenever a
		 * recovery is written into MySQL.
		 */
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
	}
	/**
	 * Parse positive integer parameters.
	 *
	 * Missing values fall back to the
	 * provided default.
	 */
	private int parseInteger(String value, int defaultValue) {
		if(value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		try {
			int parsedValue = Integer.parseInt(value.trim());
			/*
			 * Let HistoryService normalize
			 * zero / negative values.
			 */
			return parsedValue;
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Invalid numeric value: " + value);
		}
	}
	/**
	 * Converts empty query parameters
	 * into null.
	 */
	private String cleanParameter(String value) {
		if(value == null) {
			return null;
		}
		String cleanValue = value.trim();
		if(cleanValue.isEmpty()) {
			return null;
		}
		return cleanValue;
	}
	/**
	 * Writes a safe JSON error response.
	 *
	 * ObjectMapper is used so special
	 * characters are escaped correctly.
	 */
	private void writeError(HttpServletResponse response, String message)
	throws IOException {
		ErrorResponse error = new ErrorResponse();
		error.setError(message == null ? "Unknown error" : message);
		mapper.writeValue(response.getWriter(), error);
	}
	/**
	 * Error JSON model.
	 *
	 * Example:
	 *
	 * {
	 *   "error" :
	 *   "To date/time cannot be earlier than From date/time"
	 * }
	 */
	public static class ErrorResponse {
		private String error;
		public ErrorResponse() {}
		public String getError() {
			return error;
		}
		public void setError(String error) {
			this.error = error;
		}
	}
}