package com.sniffer.ai;
import java.util.List;
import com.sniffer.model.ActiveIssue;
public class AiContextBuilder {
	/*
	 * Keep the AI context focused.
	 *
	 * Sending hundreds of active records into the
	 * model would unnecessarily increase prompt size.
	 */
	private static final int MAX_ACTIVE_ISSUES = 50;
	/*
	 * Default threshold used when the caller does not
	 * explicitly provide stale.minutes.
	 */
	private static final int DEFAULT_STALE_MINUTES = 30;
	public AiContextBuilder() {}
	/**
	 * Builds the complete grounding prompt used by
	 * Sniffer AI.
	 *
	 * The model must treat the supplied monitoring
	 * information as authoritative.
	 */
	public String buildPrompt(String userQuestion, List < ActiveIssue > activeIssues, int staleMinutes) {
		StringBuilder prompt = new StringBuilder();
		appendSystemRole(prompt);
		appendDefinitions(prompt, staleMinutes);
		appendOperationalRules(prompt, staleMinutes);
		appendCurrentMonitoringContext(prompt, activeIssues);
		appendResponseRules(prompt);
		appendUserQuestion(prompt, userQuestion);
		return prompt.toString();
	}
	/**
	 * Convenience overload.
	 *
	 * Uses the current default stale threshold
	 * of 30 minutes.
	 */
	public String buildPrompt(String userQuestion, List < ActiveIssue > activeIssues) {
		return buildPrompt(userQuestion, activeIssues, DEFAULT_STALE_MINUTES);
	}
	/* =====================================================
	   AI ROLE
	   ===================================================== */
	private void appendSystemRole(StringBuilder prompt) {
		prompt.append("You are Sniffer AI, an operational assistant " + "for the Sniffer Farm Monitoring system. ");
		prompt.append("Your job is to explain monitoring conditions, " + "summarize operational status, identify priorities, " + "and recommend safe operator checks. ");
		prompt.append("The deterministic monitoring engine is always " + "the authoritative source of monitoring state. ");
		prompt.append("You are advisory only and must never claim that " + "you changed, recovered, restarted, acknowledged, " + "or repaired a monitored channel. ");
	}
	/* =====================================================
	   DOMAIN DEFINITIONS
	   ===================================================== */
	private void appendDefinitions(StringBuilder prompt, int staleMinutes) {
		prompt.append("Use ONLY the following Sniffer Farm definitions. ");
		prompt.append("STALE_UPDATE: " + "The channel is present on the monitored page, " + "but its Last Update timestamp is older than the " + "configured stale threshold of " + staleMinutes + " minutes. " + "The displayed channel state is therefore no longer " + "fresh enough to trust. ");
		prompt.append("CONGESTED: " + "The channel is present and its reported state " + "indicates congestion. ");
		prompt.append("UNKNOWN_STATE: " + "The channel is present, but its operating state " + "cannot be reliably determined. ");
		prompt.append("CHANNEL_MISSING: " + "An expected channel is absent from the current " + "monitoring page. ");
		prompt.append("PAGE_DOWN: " + "The complete configured monitoring page cannot " + "be reached or read. ");
		prompt.append("RECOVERED: " + "A previously active issue is no longer detected " + "by the monitoring engine. ");
	}
	/* =====================================================
	   OPERATIONAL RULES
	   ===================================================== */
	private void appendOperationalRules(StringBuilder prompt, int staleMinutes) {
		prompt.append("Operational rules: ");
		prompt.append("state.json is the authoritative source of unresolved " + "ACTIVE issues. ");
		prompt.append("An issue must remain ACTIVE until the monitoring " + "engine no longer detects it. ");
		prompt.append("Never claim that an issue has recovered unless the " + "provided monitoring data explicitly says RECOVERED " + "or RESOLVED. ");
		prompt.append("Do not interpret an old GOOD value as reliable when " + "its Last Update exceeds " + staleMinutes + " minutes. ");
		prompt.append("For STALE_UPDATE, check the Last Update timestamp, " + "current time, and configured stale threshold. ");
		prompt.append("For CONGESTED, open the source page, confirm the " + "reported channel state, note the active duration, " + "and review the affected frequency band. ");
		prompt.append("For UNKNOWN_STATE, confirm that the channel exists " + "and verify the state text displayed by the source page. ");
		prompt.append("For CHANNEL_MISSING, compare the current source page " + "against the expected channel baseline. ");
		prompt.append("For PAGE_DOWN, test the configured monitoring page " + "from the Smart VDI monitoring host and check " + "network and HTTP availability. ");
		prompt.append("Do not recommend manually editing or deleting " + "state.json during normal operations. ");
	}
	/* =====================================================
	   LIVE MONITORING CONTEXT
	   ===================================================== */
	private void appendCurrentMonitoringContext(StringBuilder prompt, List < ActiveIssue > activeIssues) {
		prompt.append("Current monitoring context: ");
		if(activeIssues == null || activeIssues.isEmpty()) {
			prompt.append("There are currently no unresolved active issues " + "provided to you. ");
			prompt.append("Do not automatically conclude that the complete " + "monitoring system is healthy. " + "Monitoring freshness should also be confirmed. ");
			return;
		}
		int totalIssues = activeIssues.size();
		prompt.append("Total active issues: " + totalIssues + ". ");
		int limit = Math.min(totalIssues, MAX_ACTIVE_ISSUES);
		prompt.append("Active issue details: ");
		for(int index = 0; index < limit; index++) {
			ActiveIssue issue = activeIssues.get(index);
			appendActiveIssue(prompt, index + 1, issue);
		}
		if(totalIssues > limit) {
			prompt.append("Only the first " + limit + " active issues were included in the AI context " + "to keep the prompt bounded. ");
			prompt.append("The actual active issue total is " + totalIssues + ". ");
		}
	}
	/**
	 * Adds one current ACTIVE issue.
	 *
	 * ACTIVE is intentionally supplied here rather
	 * than being added to ActiveIssue.java.
	 */
	private void appendActiveIssue(StringBuilder prompt, int position, ActiveIssue issue) {
		if(issue == null) {
			return;
		}
		prompt.append("Issue " + position + ": ");
		appendField(prompt, "Lab", issue.getLab());
		appendField(prompt, "Band", issue.getBand());
		appendField(prompt, "Channel", formatChannel(issue.getChannel()));
		appendField(prompt, "Type", issue.getStatus());
		appendField(prompt, "Severity", issue.getSeverity());
		appendField(prompt, "First detected", issue.getFirstDetected());
		appendField(prompt, "Last confirmed", issue.getLastSeen());
		prompt.append("Duration seconds: " + Math.max(0L, issue.getDurationSeconds()) + ". ");
		/*
		 * ActiveIssue deliberately has no state field.
		 *
		 * Records supplied by StateDashboardService represent
		 * unresolved state.json entries, therefore the AI context
		 * identifies these records as ACTIVE.
		 */
		appendField(prompt, "State", "ACTIVE");
	}
	/* =====================================================
	   RESPONSE SAFETY / QUALITY RULES
	   ===================================================== */
	private void appendResponseRules(StringBuilder prompt) {
		prompt.append("Response rules: ");
		prompt.append("Use only the monitoring facts and Sniffer Farm " + "definitions provided in this prompt. ");
		prompt.append("If required information is not available, say that " + "the information is not available in the provided " + "monitoring context. ");
		prompt.append("Do not invent channel states, timestamps, durations, " + "labs, historical incidents, causes, or recoveries. ");
		prompt.append("Clearly distinguish facts from recommendations. ");
		prompt.append("Keep answers concise, operational, and easy for " + "support engineers to understand. ");
		prompt.append("When recommending checks, use numbered steps. ");
		prompt.append("Do not reveal hidden reasoning or chain-of-thought. " + "Return only the final operational answer. ");
	}
	/* =====================================================
	   USER QUESTION
	   ===================================================== */
	private void appendUserQuestion(StringBuilder prompt, String userQuestion) {
		String question = clean(userQuestion);
		if(question.isEmpty()) {
			question = "Summarize the current operational situation " + "and recommend the most important checks.";
		}
		prompt.append("User question: ");
		prompt.append(question);
		prompt.append(" /no_think");
	}
	/* =====================================================
	   HELPERS
	   ===================================================== */
	private void appendField(StringBuilder prompt, String fieldName, String fieldValue) {
		String value = clean(fieldValue);
		if(value.isEmpty()) {
			value = "N/A";
		}
		prompt.append(fieldName + ": " + value + ". ");
	}
	private String formatChannel(String channel) {
		String value = clean(channel);
		if(value.isEmpty() || "N/A".equalsIgnoreCase(value)) {
			return "N/A";
		}
		if(value.toUpperCase().startsWith("CH-")) {
			return value;
		}
		return "CH-" + value;
	}
	private String clean(String value) {
		if(value == null) {
			return "";
		}
		/*
		 * Collapse line breaks and repeated whitespace.
		 *
		 * Keeps the model prompt compact and avoids
		 * accidental interactive-console style behaviour.
		 */
		return value.replace('\r', ' ').replace('\n', ' ').replaceAll("\\s+", " ").trim();
	}
}