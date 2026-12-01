package com.sniffer.servlet;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.ai.AiContextBuilder;
import com.sniffer.model.ActiveIssue;
import com.sniffer.model.AiResponse;
import com.sniffer.service.AiService;
import com.sniffer.service.OpenAiService;
import com.sniffer.service.StateDashboardService;

@WebServlet("/api/ai/ask")
public class AiAssistantServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private StateDashboardService dashboardService;
	private AiService aiService;
	private AiContextBuilder contextBuilder;
	private ObjectMapper mapper;
	@Override
	public void init() throws ServletException {
		dashboardService = new StateDashboardService();
		aiService = new OpenAiService();
		contextBuilder = new AiContextBuilder();
		mapper = new ObjectMapper();
	}
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
	throws ServletException, IOException {
		configureResponse(response);
		try {
			/*
			 * Expected request:
			 *
			 * {
			 *     "question": "Which channels are congested?"
			 * }
			 */
			JsonNode requestJson = mapper.readTree(request.getReader());
			String question = extractQuestion(requestJson);
			/*
			 * Validate the question before reading
			 * monitoring state or calling the AI service.
			 */
			if(question == null || question.trim().isEmpty()) {
				writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Question cannot be empty.");
				return;
			}
			/*
			 * Read current unresolved issues.
			 *
			 * StateDashboardService remains responsible
			 * for reading state.json.
			 */
			List < ActiveIssue > issues = dashboardService.getActiveIssues();
			/*
			 * Build the complete grounded prompt.
			 *
			 * AiContextBuilder also represents each
			 * supplied current issue as ACTIVE.
			 */
			String context = contextBuilder.buildPrompt(question.trim(), issues);
			/*
			 * Pass grounded monitoring context to
			 * the configured AI implementation.
			 */
			AiResponse aiResponse = aiService.ask(context, question.trim());
			/*
			 * Defensive handling in case an implementation
			 * unexpectedly returns null.
			 */
			if(aiResponse == null) {
				writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "AI service returned no response.");
				return;
			}
			response.setStatus(HttpServletResponse.SC_OK);
			mapper.writerWithDefaultPrettyPrinter().writeValue(response.getWriter(), aiResponse);
		} catch (Exception e) {
			/*
			 * Replace with Log4j2 logging later if preferred.
			 * Keeping printStackTrace for now matches the
			 * existing simple servlet troubleshooting approach.
			 */
			e.printStackTrace();
			writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to process AI request.");
		}
	}
	/**
	 * Sets JSON and no-cache headers.
	 */
	private void configureResponse(HttpServletResponse response) {
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
	}
	/**
	 * Extracts the question field safely from
	 * the incoming JSON request.
	 */
	private String extractQuestion(JsonNode requestJson) {
		if(requestJson == null || !requestJson.has("question") || requestJson.get("question").isNull()) {
			return null;
		}
		return requestJson.get("question").asText();
	}
	/**
	 * Writes a standard AiResponse error object.
	 */
	private void writeError(HttpServletResponse response, int status, String message)
	throws IOException {
		response.setStatus(status);
		AiResponse error = AiResponse.failure(message);
		mapper.writerWithDefaultPrettyPrinter().writeValue(response.getWriter(), error);
	}
}