package com.sniffer.servlet;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.service.HistoryService;
import com.sniffer.service.HistoryService.HistorySummary;

@WebServlet("/api/history/summary")
public class HistorySummaryServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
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
			 * =====================================
			 * DATE / TIME FILTERS
			 * =====================================
			 *
			 * Expected browser format:
			 *
			 * 2026-11-29T08:00
			 */
			String from = cleanParameter(request.getParameter("from"));
			String to = cleanParameter(request.getParameter("to"));
			/*
			 * =====================================
			 * LAB FILTER
			 * =====================================
			 *
			 * Examples:
			 *
			 * LAB2
			 * LAB4
			 */
			String lab = cleanParameter(request.getParameter("lab"));
			/*
			 * =====================================
			 * CHANNEL FILTER
			 * =====================================
			 *
			 * Both formats are supported:
			 *
			 * 42
			 * CH-42
			 */
			String channel = cleanParameter(request.getParameter("channel"));
			/*
			 * =====================================
			 * ISSUE FILTER
			 * =====================================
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
			 * =====================================
			 * QUERY MYSQL SUMMARY
			 * =====================================
			 *
			 * HistoryService applies the same
			 * filters used by the Historical
			 * Events table.
			 */
			HistorySummary summary = historyService.getHistorySummary(from, to, lab, channel, issue);
			/*
			 * =====================================
			 * SUCCESS RESPONSE
			 * =====================================
			 */
			response.setStatus(HttpServletResponse.SC_OK);
			mapper.writerWithDefaultPrettyPrinter().writeValue(response.getWriter(), summary);
		} catch (IllegalArgumentException e) {
			/*
			 * Invalid user-supplied filter.
			 *
			 * Examples:
			 *
			 * Invalid date/time
			 * To date earlier than From date
			 */
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			writeError(response, e.getMessage());
		} catch (Exception e) {
			/*
			 * Unexpected database or
			 * application failure.
			 */
			e.printStackTrace();
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			writeError(response, "Unable to load historical event summary");
		}
	}
	/**
	 * Configure the endpoint as a non-cached
	 * JSON response.
	 */
	private void configureResponse(HttpServletResponse response) {
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		/*
		 * A recovery can be inserted into MySQL
		 * at any time, so the browser should not
		 * reuse an old analytics response.
		 */
		response.setHeader("Cache-Control", "no-store, no-cache, " + "must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
	}
	/**
	 * Converts blank query parameters into null.
	 *
	 * A null value means that the corresponding
	 * filter is not applied by HistoryService.
	 */
	private String cleanParameter(String value) {
		if(value == null) {
			return null;
		}
		String cleanValue = value.trim();
		if(cleanValue.isEmpty() || "ALL".equalsIgnoreCase(cleanValue)) {
			return null;
		}
		return cleanValue;
	}
	/**
	 * Writes a JSON error response using Jackson.
	 */
	private void writeError(HttpServletResponse response, String message)
	throws IOException {
		ErrorResponse error = new ErrorResponse();
		if(message == null || message.trim().isEmpty()) {
			error.setError("Unknown error");
		} else {
			error.setError(message);
		}
		mapper.writeValue(response.getWriter(), error);
	}
	/**
	 * JSON error response model.
	 *
	 * Example:
	 *
	 * {
	 *   "error":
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