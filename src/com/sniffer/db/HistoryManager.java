package com.sniffer.db;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.logging.log4j.Logger;
import com.sniffer.model.RecoveredIssue;
import com.sniffer.util.LoggerUtil;

public class HistoryManager {
	private static final Logger LOGGER = LoggerUtil.getLogger(HistoryManager.class);
	private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
	private static final String INSERT_SQL = "INSERT INTO sniffer_alert_history " + "(" + "lab_name, " + "band, " + "channel, " + "alert_type, " + "severity, " + "first_detected, " + "last_seen, " + "recovered_at, " + "duration_seconds, " + "final_state" + ") " + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
	public void saveRecoveredIssue(RecoveredIssue issue)
	throws Exception {
		if(issue == null) {
			throw new IllegalArgumentException("RecoveredIssue cannot be null");
		}
		try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
			statement.setString(1, issue.getLab());
			statement.setString(2, issue.getBand());
			statement.setString(3, issue.getChannel());
			statement.setString(4, issue.getAlertType());
			statement.setString(5, issue.getSeverity());
			statement.setTimestamp(6, toTimestamp(issue.getFirstDetected()));
			statement.setTimestamp(7, toTimestamp(issue.getLastSeen()));
			statement.setTimestamp(8, toTimestamp(issue.getRecoveredAt()));
			statement.setLong(9, issue.getDurationSeconds());
			statement.setString(10, issue.getFinalState());
			int rows = statement.executeUpdate();
			if(rows == 1) {
				LOGGER.info("Historical event saved : " + "Lab={} | " + "Band={} | " + "Channel={} | " + "Alert={} | " + "Started={} | " + "Recovered={} | " + "Duration={} sec", issue.getLab(), issue.getBand(), issue.getChannel(), issue.getAlertType(), issue.getFirstDetected(), issue.getRecoveredAt(), issue.getDurationSeconds());
			} else {
				LOGGER.warn("Unexpected history insert result. " + "Rows affected : {}", rows);
			}
		}
	}
	private Timestamp toTimestamp(String value)
	throws Exception {
		if(value == null || value.trim().isEmpty()) {
			return null;
		}
		SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT);
		formatter.setLenient(false);
		Date parsed = formatter.parse(value);
		return new Timestamp(parsed.getTime());
	}
}