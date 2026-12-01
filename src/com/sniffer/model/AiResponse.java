package com.sniffer.model;
/**
 * Represents the response returned by the AI analysis.
 *
 * This class is intentionally independent from ActiveIssue so that
 * AI functionality does not affect the existing dashboard API.
 */
public class AiResponse {
	private boolean success;
	private String answer;
	private String error;
	public AiResponse() {}
	public AiResponse(boolean success, String answer, String error) {
		this.success = success;
		this.answer = answer;
		this.error = error;
	}
	public static AiResponse success(String answer) {
		return new AiResponse(true, answer, null);
	}
	public static AiResponse failure(String error) {
		return new AiResponse(false, null, error);
	}
	public boolean isSuccess() {
		return success;
	}
	public void setSuccess(boolean success) {
		this.success = success;
	}
	public String getAnswer() {
		return answer;
	}
	public void setAnswer(String answer) {
		this.answer = answer;
	}
	public String getError() {
		return error;
	}
	public void setError(String error) {
		this.error = error;
	}
}