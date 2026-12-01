package com.sniffer.service;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sniffer.model.AiResponse;
/**
 * Calls a locally hosted Ollama model.
 *
 * This service does not modify monitoring state.
 * It only sends the grounded prompt created by
 * AiContextBuilder to Ollama and returns the answer.
 */
public class OpenAiService implements AiService {
	/*
	 * Default Ollama REST endpoint.
	 *
	 * localhost means Ollama must be running on the
	 * same Smart VDI where Tomcat is running.
	 */
	private static final String DEFAULT_OLLAMA_URL = "http://localhost:11434/api/generate";
	/*
	 * Change this default to the model installed
	 * in your Ollama environment.
	 *
	 * You can override it using:
	 *
	 * JVM property:
	 * -Dsniffer.ai.model=qwen2.5:7b
	 *
	 * or environment variable:
	 * SNIFFER_AI_MODEL=qwen2.5:7b
	 */
	private static final String DEFAULT_MODEL = "sniffer-ai:latest";
	/*
	 * Time allowed to establish the HTTP connection.
	 */
	private static final int CONNECT_TIMEOUT_MS = 10 * 1000;
	/*
	 * Local models may require time to load and generate.
	 *
	 * Five minutes is intentionally allowed for the
	 * initial implementation.
	 */
	private static final int READ_TIMEOUT_MS = 5 * 60 * 1000;
	/*
	 * Limits the maximum response body that this
	 * application will read from Ollama.
	 *
	 * 2 MB is more than enough for an operational answer
	 * while protecting Tomcat from an unexpectedly large
	 * response.
	 */
	private static final int MAX_RESPONSE_CHARS = 2 * 1024 * 1024;
	private final ObjectMapper mapper;
	private final String ollamaUrl;
	private final String modelName;
	/**
	 * Default constructor.
	 *
	 * Reads optional configuration from JVM properties
	 * or environment variables.
	 */
	public OpenAiService() {
		this.mapper = new ObjectMapper();
		this.ollamaUrl = resolveSetting("sniffer.ai.ollama.url", "SNIFFER_AI_OLLAMA_URL", DEFAULT_OLLAMA_URL);
		this.modelName = resolveSetting("sniffer.ai.model", "SNIFFER_AI_MODEL", DEFAULT_MODEL);
	}
	/**
	 * Constructor useful for controlled configuration
	 * and later unit testing.
	 */
	public OpenAiService(String ollamaUrl, String modelName) {
		this.mapper = new ObjectMapper();
		this.ollamaUrl = requireValue(ollamaUrl, "Ollama URL");
		this.modelName = requireValue(modelName, "Ollama model name");
	}
	/**
	 * Sends the grounded monitoring prompt to Ollama.
	 *
	 * AiContextBuilder has already included:
	 *
	 * - Sniffer Farm definitions
	 * - operational rules
	 * - current active issues
	 * - ACTIVE state information
	 * - the user's question
	 *
	 * Therefore, this method sends context directly as
	 * the Ollama prompt. It does not append the question
	 * for a second time.
	 */
	@Override
	public AiResponse ask(String context, String question) {
		if(question == null || question.trim().isEmpty()) {
			return AiResponse.failure("Question cannot be empty.");
		}
		if(context == null || context.trim().isEmpty()) {
			return AiResponse.failure("Monitoring context is not available.");
		}
		HttpURLConnection connection = null;
		try {
			connection = openConnection();
			byte[] requestBody = createRequestBody(context.trim());
			connection.setFixedLengthStreamingMode(requestBody.length);
			writeRequest(connection, requestBody);
			int httpStatus = connection.getResponseCode();
			if(httpStatus < 200 || httpStatus >= 300) {
				String errorBody = readResponseBody(connection.getErrorStream());
				String errorMessage = extractOllamaError(errorBody);
				return AiResponse.failure("Ollama request failed with HTTP " + httpStatus + ": " + errorMessage);
			}
			String responseBody = readResponseBody(connection.getInputStream());
			return parseSuccessfulResponse(responseBody);
		} catch (SocketTimeoutException e) {
			return AiResponse.failure("Ollama request timed out. " + "The model may still be loading or " + "the response took too long.");
		} catch (IOException e) {
			return AiResponse.failure("Unable to connect to Ollama at " + ollamaUrl + ". Confirm that Ollama is running " + "and the model is installed. Details: " + safeMessage(e));
		} catch (Exception e) {
			return AiResponse.failure("Unexpected error while processing " + "the Ollama request: " + safeMessage(e));
		} finally {
			if(connection != null) {
				connection.disconnect();
			}
		}
	}
	/**
	 * Opens and configures the HTTP connection.
	 */
	private HttpURLConnection openConnection()
	throws IOException {
		URL url = new URL(ollamaUrl);
		HttpURLConnection connection = (HttpURLConnection) url.openConnection();
		connection.setRequestMethod("POST");
		connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
		connection.setReadTimeout(READ_TIMEOUT_MS);
		connection.setDoOutput(true);
		connection.setUseCaches(false);
		connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
		connection.setRequestProperty("Accept", "application/json");
		return connection;
	}
	/**
	 * Creates this Ollama request:
	 *
	 * {
	 *   "model": "qwen2.5:7b",
	 *   "prompt": "...",
	 *   "stream": false,
	 *   "keep_alive": "10m",
	 *   "options": {
	 *     "temperature": 0.2,
	 *     "num_predict": 700
	 *   }
	 * }
	 */
	private byte[] createRequestBody(String prompt)
	throws IOException {
		ObjectNode requestJson = mapper.createObjectNode();
		requestJson.put("model", modelName);
		requestJson.put("prompt", prompt);
		/*
		 * Streaming is disabled because the servlet
		 * expects one complete JSON response.
		 */
		requestJson.put("stream", false);
		/*
		 * Keeps the model in memory for subsequent
		 * questions, reducing repeated model-load delay.
		 */
		requestJson.put("keep_alive", "10m");
		ObjectNode options = requestJson.putObject("options");
		/*
		 * Low temperature makes operational responses
		 * more consistent and less creative.
		 */
		options.put("temperature", 0.2);
		/*
		 * Limits generated output length.
		 */
		options.put("num_predict", 350);
		return mapper.writeValueAsString(requestJson).getBytes(StandardCharsets.UTF_8);
	}
	/**
	 * Writes the request JSON to Ollama.
	 */
	private void writeRequest(HttpURLConnection connection, byte[] requestBody)
	throws IOException {
		try (OutputStream outputStream = connection.getOutputStream()) {
			outputStream.write(requestBody);
			outputStream.flush();
		}
	}
	/**
	 * Parses a successful Ollama /api/generate response.
	 *
	 * Expected response includes:
	 *
	 * {
	 *   "model": "...",
	 *   "response": "Generated answer",
	 *   "done": true
	 * }
	 */
	private AiResponse parseSuccessfulResponse(String responseBody) {
		if(responseBody == null || responseBody.trim().isEmpty()) {
			return AiResponse.failure("Ollama returned an empty response.");
		}
		try {
			JsonNode responseJson = mapper.readTree(responseBody);
			if(responseJson == null) {
				return AiResponse.failure("Ollama returned invalid JSON.");
			}
			/*
			 * Ollama can return an error field even when
			 * a response body is available.
			 */
			JsonNode errorNode = responseJson.get("error");
			if(errorNode != null && !errorNode.isNull() && !errorNode.asText().trim().isEmpty()) {
				return AiResponse.failure("Ollama error: " + errorNode.asText().trim());
			}
			JsonNode answerNode = responseJson.get("response");
			if(answerNode == null || answerNode.isNull()) {
				return AiResponse.failure("Ollama response does not contain " + "the expected 'response' field.");
			}
			String rawAnswer = answerNode.asText().trim();
			if(rawAnswer.isEmpty()) {
				return AiResponse.failure("Ollama generated an empty answer.");
			}
			String answer = removeThinkingContent(rawAnswer);
			if(answer.isEmpty()) {
				return AiResponse.failure("Ollama generated reasoning but did not return " + "a final operational answer.");
			}
			return AiResponse.success(answer);
		} catch (Exception e) {
			return AiResponse.failure("Unable to parse Ollama response: " + safeMessage(e));
		}
	}
	/**
	 * Extracts a useful error from an unsuccessful
	 * Ollama HTTP response.
	 */
	private String extractOllamaError(String errorBody) {
		if(errorBody == null || errorBody.trim().isEmpty()) {
			return "No error details were returned.";
		}
		try {
			JsonNode errorJson = mapper.readTree(errorBody);
			if(errorJson != null && errorJson.has("error") && !errorJson.get("error").isNull()) {
				String message = errorJson.get("error").asText().trim();
				if(!message.isEmpty()) {
					return message;
				}
			}
		} catch (Exception ignored) {
			/*
			 * The response may be plain text rather
			 * than valid JSON. Return a safe portion.
			 */
		}
		return truncate(errorBody.trim(), 500);
	}
	/**
	 * Reads the HTTP response using UTF-8.
	 */
	private String readResponseBody(InputStream inputStream)
	throws IOException {
		if(inputStream == null) {
			return "";
		}
		StringBuilder response = new StringBuilder();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
			char[] buffer = new char[4096];
			int charsRead;
			while((charsRead = reader.read(buffer)) != -1) {
				if(response.length() + charsRead > MAX_RESPONSE_CHARS) {
					throw new IOException("Ollama response exceeded the " + "maximum allowed size.");
				}
				response.append(buffer, 0, charsRead);
			}
		}
		return response.toString();
	}
	/**
	 * Resolves configuration in this order:
	 *
	 * 1. JVM system property
	 * 2. Environment variable
	 * 3. Default value
	 */
	private String resolveSetting(String propertyName, String environmentName, String defaultValue) {
		String value = System.getProperty(propertyName);
		if(value != null && !value.trim().isEmpty()) {
			return value.trim();
		}
		value = System.getenv(environmentName);
		if(value != null && !value.trim().isEmpty()) {
			return value.trim();
		}
		return defaultValue;
	}
	/**
	 * Validates constructor configuration.
	 */
	private String requireValue(String value, String fieldName) {
		if(value == null || value.trim().isEmpty()) {
			throw new IllegalArgumentException(fieldName + " cannot be empty.");
		}
		return value.trim();
	}
	/**
	 * Returns a safe exception message.
	 */
	private String safeMessage(Exception exception) {
		if(exception == null || exception.getMessage() == null || exception.getMessage().trim().isEmpty()) {
			return exception == null ? "Unknown error" : exception.getClass().getSimpleName();
		}
		return exception.getMessage().trim();
	}
	/**
	 * Restricts large error messages returned to
	 * the browser.
	 */
	private String truncate(String value, int maximumLength) {
		if(value == null) {
			return "";
		}
		if(value.length() <= maximumLength) {
			return value;
		}
		return value.substring(0, maximumLength) + "...";
	}
	/**
	 * Removes Qwen reasoning blocks before the answer
	 * is returned to the dashboard.
	 *
	 * Examples:
	 *
	 * <think>
	 * internal reasoning...
	 * </think>
	 *
	 * Final answer...
	 */
	 private String removeThinkingContent(String value) {
		if(value == null || value.trim().isEmpty()) {
			return "";
		}
		String cleaned = value;
		/*
		 * Remove complete <think>...</think> blocks.
		 *
		 * (?s) allows the expression to span multiple lines.
		 * (?i) makes the tag match case-insensitive.
		 */
		cleaned = cleaned.replaceAll("(?is)<think>.*?</think>", "");
		/*
		 * Defensive case:
		 *
		 * If generation stopped before </think>,
		 * do not expose incomplete reasoning.
		 */
		int openThink = cleaned.toLowerCase().indexOf("<think>");
		if(openThink >= 0) {
			cleaned = cleaned.substring(0, openThink);
		}
		/*
		 * Remove any stray reasoning tags.
		 */
		cleaned = cleaned.replaceAll("(?i)</?think>", "").trim();
		return cleaned;
	}
}