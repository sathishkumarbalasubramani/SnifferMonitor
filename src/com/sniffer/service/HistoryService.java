package com.sniffer.service;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

import com.sniffer.db.DatabaseConnection;
import com.sniffer.model.RecoveredIssue;

public class HistoryService {
	private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
	private static final int DEFAULT_PAGE = 1;
	private static final int DEFAULT_PAGE_SIZE = 50;
	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_EXPORT_RECORDS = 10000;
	/**
	 * Compatibility method.
	 *
	 * Returns the latest 50 records without filters.
	 * Existing test classes can continue using this method.
	 */
	public List < RecoveredIssue > getHistory()
	throws Exception {
		HistoryPage historyPage = getHistory(DEFAULT_PAGE, DEFAULT_PAGE_SIZE, null, null, null, null, null);
		return historyPage.getRecords();
	}
	/**
	 * Returns filtered, sorted and paginated
	 * historical events.
	 *
	 * Filters:
	 *
	 * fromDateTime - recovered from this time
	 * toDateTime   - recovered up to this time
	 * lab          - LAB2 / LAB4
	 * channel      - 42 or CH-42
	 * alertType    - CONGESTED, STALE_UPDATE, etc.
	 */
	public HistoryPage getHistory(int page, int pageSize, String fromDateTime, String toDateTime, String lab, String channel, String alertType)
	throws Exception {
		int safePage = normalisePage(page);
		int safePageSize = normalisePageSize(pageSize);
		Timestamp fromTimestamp = parseTimestamp(fromDateTime, false);
		Timestamp toTimestamp = parseTimestamp(toDateTime, true);
		validateDateRange(fromTimestamp, toTimestamp);
		String safeLab = normaliseUpperCaseFilter(lab);
		String safeChannel = normaliseChannel(channel);
		String safeAlertType = normaliseUpperCaseFilter(alertType);
		QueryFilter queryFilter = buildQueryFilter(fromTimestamp, toTimestamp, safeLab, safeChannel, safeAlertType);
		long totalRecords = countHistory(queryFilter);
		int totalPages = calculateTotalPages(totalRecords, safePageSize);
		/*
		 * If the requested page is larger than
		 * the available page count, return the
		 * final available page.
		 */
		if(totalPages > 0 && safePage > totalPages) {
			safePage = totalPages;
		}
		int offset = (safePage - 1) * safePageSize;
		List < RecoveredIssue > records = loadHistory(queryFilter, safePageSize, offset);
		HistoryPage result = new HistoryPage();
		result.setRecords(records);
		result.setPage(safePage);
		result.setPageSize(safePageSize);
		result.setTotalRecords(totalRecords);
		result.setTotalPages(totalPages);
		result.setHasPrevious(safePage > 1);
		result.setHasNext(totalPages > 0 && safePage < totalPages);
		return result;
	}
	/**
	 * Builds the WHERE clause and JDBC parameters.
	 *
	 * PreparedStatement parameters prevent values
	 * from being concatenated directly into SQL.
	 */
	private QueryFilter buildQueryFilter(Timestamp fromTimestamp, Timestamp toTimestamp, String lab, String channel, String alertType) {
		StringBuilder whereClause = new StringBuilder(" WHERE 1 = 1 ");
		List < Object > parameters = new ArrayList < Object > ();
		/*
		 * Historical period is based on the
		 * time the issue recovered.
		 */
		if(fromTimestamp != null) {
			whereClause.append(" AND recovered_at >= ? ");
			parameters.add(fromTimestamp);
		}
		if(toTimestamp != null) {
			whereClause.append(" AND recovered_at <= ? ");
			parameters.add(toTimestamp);
		}
		if(lab != null) {
			whereClause.append(" AND UPPER(lab_name) = ? ");
			parameters.add(lab);
		}
		if(channel != null) {
			whereClause.append(" AND channel = ? ");
			parameters.add(channel);
		}
		if(alertType != null) {
			whereClause.append(" AND UPPER(alert_type) = ? ");
			parameters.add(alertType);
		}
		return new QueryFilter(whereClause.toString(), parameters);
	}
	/**
	 * Loads one page of historical events.
	 */
	private List < RecoveredIssue > loadHistory(QueryFilter queryFilter, int pageSize, int offset)
	throws Exception {
		List < RecoveredIssue > records = new ArrayList < RecoveredIssue > ();
		String sql = "SELECT " + "id, " + "lab_name, " + "band, " + "channel, " + "alert_type, " + "severity, " + "first_detected, " + "last_seen, " + "recovered_at, " + "duration_seconds, " + "final_state " + "FROM sniffer_alert_history " + queryFilter.getWhereClause() + "ORDER BY recovered_at DESC, id DESC " + "LIMIT ? OFFSET ?";
		try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
			int nextParameter = setParameters(statement, queryFilter.getParameters());
			statement.setInt(nextParameter++, pageSize);
			statement.setInt(nextParameter, offset);
			try (ResultSet resultSet = statement.executeQuery()) {
				while(resultSet.next()) {
					records.add(mapRecoveredIssue(resultSet));
				}
			}
		}
		return records;
	}
	/**
	 * Counts the complete result set matching
	 * the selected filters.
	 */
	private long countHistory(QueryFilter queryFilter) throws Exception {
		String sql = "SELECT COUNT(*) " + "FROM sniffer_alert_history " + queryFilter.getWhereClause();
		try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
			setParameters(statement, queryFilter.getParameters());
			try (ResultSet resultSet = statement.executeQuery()) {
				if(resultSet.next()) {
					return resultSet.getLong(1);
				}
			}
		}
		return 0L;
	}
	
	/**
	 * Sets all dynamic SQL parameters.
	 *
	 * Returns the next unused JDBC parameter index.
	 */
	private int setParameters(PreparedStatement statement, List < Object > parameters)
	throws Exception {
		int parameterIndex = 1;
		for(Object value: parameters) {
			if(value instanceof Timestamp) {
				statement.setTimestamp(parameterIndex,
					(Timestamp) value);
			} else {
				statement.setString(parameterIndex, String.valueOf(value));
			}
			parameterIndex++;
		}
		return parameterIndex;
	}
	/**
	 * Maps one database row into RecoveredIssue.
	 */
	private RecoveredIssue mapRecoveredIssue(ResultSet resultSet)
	throws Exception {
		RecoveredIssue issue = new RecoveredIssue();
		issue.setId(resultSet.getLong("id"));
		issue.setLab(resultSet.getString("lab_name"));
		issue.setBand(resultSet.getString("band"));
		issue.setChannel(resultSet.getString("channel"));
		issue.setAlertType(resultSet.getString("alert_type"));
		issue.setSeverity(resultSet.getString("severity"));
		issue.setFirstDetected(formatTimestamp(resultSet.getTimestamp("first_detected")));
		issue.setLastSeen(formatTimestamp(resultSet.getTimestamp("last_seen")));
		issue.setRecoveredAt(formatTimestamp(resultSet.getTimestamp("recovered_at")));
		issue.setDurationSeconds(resultSet.getLong("duration_seconds"));
		issue.setFinalState(resultSet.getString("final_state"));
		return issue;
	}
	/**
	 * Formats the database timestamp using the
	 * application's standard backend format.
	 *
	 * The browser later displays it as:
	 *
	 * 18-Nov-2026 08:24
	 */
	private String formatTimestamp(Timestamp timestamp) {
		if(timestamp == null) {
			return null;
		}
		SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT);
		return formatter.format(timestamp);
	}
	/**
	 * Parses values from an HTML datetime-local field.
	 *
	 * Supported examples:
	 *
	 * 2026-11-18T08:00
	 * 2026-11-18T08:00:30
	 * 2026-11-18 08:00
	 * 2026-11-18 08:00:30
	 *
	 * For a To value without seconds, ":59" is
	 * appended so the complete selected minute
	 * is included.
	 */
	private Timestamp parseTimestamp(String value, boolean endOfMinute) {
		if(value == null || value.trim().isEmpty()) {
			return null;
		}
		String normalised = value.trim().replace('T', ' ');
		if(normalised.length() == 16) {
			normalised += endOfMinute ? ":59" : ":00";
		}
		if(normalised.length() != 19) {
			throw new IllegalArgumentException("Invalid date/time value: " + value + ". Expected format: " + "yyyy-MM-ddTHH:mm");
		}
		try {
			SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT);
			formatter.setLenient(false);
			return new Timestamp(formatter.parse(normalised).getTime());
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid date/time value: " + value + ". Expected format: " + "yyyy-MM-ddTHH:mm", e);
		}
	}
	/**
	 * Ensures that To is not earlier than From.
	 */
	private void validateDateRange(Timestamp fromTimestamp, Timestamp toTimestamp) {
		if(fromTimestamp != null && toTimestamp != null && toTimestamp.before(fromTimestamp)) {
			throw new IllegalArgumentException("To date/time cannot be earlier " + "than From date/time");
		}
	}
	private int normalisePage(int page) {
		if(page < 1) {
			return DEFAULT_PAGE;
		}
		return page;
	}
	private int normalisePageSize(int pageSize) {
		if(pageSize < 1) {
			return DEFAULT_PAGE_SIZE;
		}
		if(pageSize > MAX_PAGE_SIZE) {
			return MAX_PAGE_SIZE;
		}
		return pageSize;
	}
	private int calculateTotalPages(long totalRecords, int pageSize) {
		if(totalRecords <= 0L) {
			return 0;
		}
		return (int)(
			(totalRecords + pageSize - 1) / pageSize);
	}
	/**
	 * Blank and ALL mean that the filter
	 * should not be applied.
	 */
	private String normaliseFilter(String value) {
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
	 * Normalizes case-insensitive values such as:
	 *
	 * lab4          -> LAB4
	 * stale_update  -> STALE_UPDATE
	 */
	private String normaliseUpperCaseFilter(String value) {
		String cleanValue = normaliseFilter(value);
		if(cleanValue == null) {
			return null;
		}
		return cleanValue.toUpperCase(Locale.ENGLISH);
	}
	/**
	 * Accepts either:
	 *
	 * 42
	 * CH-42
	 *
	 * and converts the value to:
	 *
	 * 42
	 */
	private String normaliseChannel(String value) {
		String cleanValue = normaliseFilter(value);
		if(cleanValue == null) {
			return null;
		}
		if(cleanValue.toUpperCase(Locale.ENGLISH).startsWith("CH-")) {
			cleanValue = cleanValue.substring(3);
		}
		cleanValue = cleanValue.trim();
		if(cleanValue.isEmpty()) {
			return null;
		}
		return cleanValue;
	}
	/**
	 * Internal query details.
	 */
	private static class QueryFilter {
		private final String whereClause;
		private final List < Object > parameters;
		QueryFilter(String whereClause, List < Object > parameters) {
			this.whereClause = whereClause;
			this.parameters = parameters;
		}
		String getWhereClause() {
			return whereClause;
		}
		List < Object > getParameters() {
			return parameters;
		}
	}
	/**
	 * Paginated API response.
	 *
	 * Jackson will serialize this object into:
	 *
	 * records
	 * page
	 * pageSize
	 * totalRecords
	 * totalPages
	 * hasPrevious
	 * hasNext
	 */
	public static class HistoryPage {
		private List < RecoveredIssue > records;
		private int page;
		private int pageSize;
		private long totalRecords;
		private int totalPages;
		private boolean hasPrevious;
		private boolean hasNext;
		public HistoryPage() {
			records = new ArrayList < RecoveredIssue > ();
		}
		public List < RecoveredIssue > getRecords() {
			return records;
		}
		public void setRecords(List < RecoveredIssue > records) {
			if(records == null) {
				this.records = new ArrayList < RecoveredIssue > ();
			} else {
				this.records = records;
			}
		}
		public int getPage() {
			return page;
		}
		public void setPage(int page) {
			this.page = page;
		}
		public int getPageSize() {
			return pageSize;
		}
		public void setPageSize(int pageSize) {
			this.pageSize = pageSize;
		}
		public long getTotalRecords() {
			return totalRecords;
		}
		public void setTotalRecords(long totalRecords) {
			this.totalRecords = totalRecords;
		}
		public int getTotalPages() {
			return totalPages;
		}
		public void setTotalPages(int totalPages) {
			this.totalPages = totalPages;
		}
		public boolean isHasPrevious() {
			return hasPrevious;
		}
		public void setHasPrevious(boolean hasPrevious) {
			this.hasPrevious = hasPrevious;
		}
		public boolean isHasNext() {
			return hasNext;
		}
		public void setHasNext(boolean hasNext) {
			this.hasNext = hasNext;
		}
	}
	
	public HistorySummary getHistorySummary(String fromDateTime, String toDateTime, String lab, String channel, String alertType) throws Exception {
		Timestamp fromTimestamp = parseTimestamp(fromDateTime, false);
		Timestamp toTimestamp = parseTimestamp(toDateTime, true);
		validateDateRange(fromTimestamp, toTimestamp);
		String safeLab = normaliseUpperCaseFilter(lab);
		String safeChannel = normaliseChannel(channel);
		String safeAlertType = normaliseUpperCaseFilter(alertType);
		QueryFilter queryFilter = buildQueryFilter(fromTimestamp, toTimestamp, safeLab, safeChannel, safeAlertType);
		String sql = "SELECT " + "UPPER(alert_type) AS alert_type, " + "COUNT(*) AS issue_count " + "FROM sniffer_alert_history " + queryFilter.getWhereClause() + "GROUP BY UPPER(alert_type) " + "ORDER BY issue_count DESC";
		HistorySummary summary = new HistorySummary();
		initialiseIssueCounts(summary);
		try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
			setParameters(statement, queryFilter.getParameters());
			try (ResultSet resultSet = statement.executeQuery()) {
				while(resultSet.next()) {
					String issue = resultSet.getString("alert_type");
					long count = resultSet.getLong("issue_count");
					summary.getIssueCounts().put(issue, count);
					summary.setTotalEvents(summary.getTotalEvents() + count);
				}
			}
		}
		return summary;
	}
	
	private void initialiseIssueCounts(HistorySummary summary) {
		summary.getIssueCounts().put("CONGESTED", 0L);
		summary.getIssueCounts().put("STALE_UPDATE", 0L);
		summary.getIssueCounts().put("UNKNOWN_STATE", 0L);
		summary.getIssueCounts().put("CHANNEL_MISSING", 0L);
		summary.getIssueCounts().put("PAGE_DOWN", 0L);
	}
	
	public static class HistorySummary {
		private long totalEvents;
		private Map < String, Long > issueCounts;
		public HistorySummary() {
			issueCounts = new LinkedHashMap < String, Long > ();
		}
		public long getTotalEvents() {
			return totalEvents;
		}
		public void setTotalEvents(long totalEvents) {
			this.totalEvents = totalEvents;
		}
		public Map < String, Long > getIssueCounts() {
			return issueCounts;
		}
		public void setIssueCounts(Map < String, Long > issueCounts) {
			if(issueCounts == null) {
				this.issueCounts = new LinkedHashMap < String, Long > ();
			} else {
				this.issueCounts = issueCounts;
			}
		}
	}
	
	/**
	 * Returns all historical records matching the
	 * selected filters for export.
	 *
	 * This does not use browser pagination.
	 *
	 * Maximum:
	 * 10,000 records per export request.
	 */
	public List < RecoveredIssue > getHistoryForExport(String fromDateTime, String toDateTime, String lab, String channel, String alertType) throws Exception {
		Timestamp fromTimestamp = parseTimestamp(fromDateTime, false);
		Timestamp toTimestamp = parseTimestamp(toDateTime, true);
		validateDateRange(fromTimestamp, toTimestamp);
		String safeLab = normaliseUpperCaseFilter(lab);
		String safeChannel = normaliseChannel(channel);
		String safeAlertType = normaliseUpperCaseFilter(alertType);
		QueryFilter queryFilter = buildQueryFilter(fromTimestamp, toTimestamp, safeLab, safeChannel, safeAlertType);
		long totalRecords = countHistory(queryFilter);
		if(totalRecords > MAX_EXPORT_RECORDS) {
			throw new IllegalArgumentException("The selected filters match " + totalRecords + " records. The maximum export limit is " + MAX_EXPORT_RECORDS + ". Please provide a narrower date range.");
		}
		return loadHistory(queryFilter, MAX_EXPORT_RECORDS, 0);
	}
	
}