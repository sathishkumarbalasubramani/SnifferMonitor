package com.sniffer.service;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.Logger;
import com.sniffer.alert.AlertFileWriter;
import com.sniffer.db.HistoryManager;
import com.sniffer.model.ActiveState;
import com.sniffer.model.AlertInfo;
import com.sniffer.model.RecoveredIssue;
import com.sniffer.monitor.AlertStateProcessor;
import com.sniffer.util.LoggerUtil;

public class MonitoringCoordinator {
	private static final Logger LOGGER = LoggerUtil.getLogger(MonitoringCoordinator.class);
	private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
	private final AlertStateProcessor stateProcessor;
	private final AlertFileWriter alertFileWriter;
	private final HistoryManager historyManager;
	public MonitoringCoordinator() {
		stateProcessor = new AlertStateProcessor();
		alertFileWriter = new AlertFileWriter();
		historyManager = new HistoryManager();
	}
	/**
	 * Processes all issues detected during the
	 * current monitoring cycle.
	 */
	public void processAlerts(List < AlertInfo > currentAlerts) {
		LOGGER.info("Alert processing started");
		if(currentAlerts == null) {
			currentAlerts = new ArrayList < AlertInfo > ();
		}
		/*
		 * Keys detected in the current
		 * monitoring cycle.
		 */
		Set < String > currentAlertKeys = new HashSet < String > ();
		try {
			/*
			 * ===================================
			 * PROCESS CURRENT ACTIVE ISSUES
			 * ===================================
			 */
			for(AlertInfo alert: currentAlerts) {
				if(alert == null) {
					continue;
				}
				String stateKey = stateProcessor.buildKey(alert);
				currentAlertKeys.add(stateKey);
				/*
				 * For a new issue:
				 *
				 * firstDetected = current time
				 * lastSeen      = current time
				 * return true
				 *
				 * For an existing issue:
				 *
				 * firstDetected remains unchanged
				 * lastSeen updates
				 * return false
				 */
				boolean newAlert = stateProcessor.shouldCreateAlert(alert);
				if(newAlert) {
					LOGGER.info("New active issue detected : {}", stateKey);
					alertFileWriter.writeAlert(alert);
				} else {
					LOGGER.debug("Existing active issue confirmed : {}", stateKey);
				}
			}
			/*
			 * ===================================
			 * DETECT RECOVERED ISSUES
			 * ===================================
			 *
			 * Use a copy because recovery
			 * processing removes entries from
			 * active state.
			 */
			Set < String > previousActiveKeys = new HashSet < String > (stateProcessor.getActiveAlerts());
			for(String previousKey: previousActiveKeys) {
				/*
				 * The issue was previously active,
				 * but was not detected during the
				 * current monitoring cycle.
				 */
				if(!currentAlertKeys.contains(previousKey)) {
					processRecovery(previousKey);
				}
			}
			/*
			 * ===================================
			 * SAVE UPDATED STATE.JSON
			 * ===================================
			 */
			stateProcessor.getStateManager().save();
			LOGGER.info("Alert processing completed " + "| Current Alerts={} " + "| Active State={}", currentAlerts.size(), stateProcessor.getStateManager().size());
		} catch (Exception e) {
			LOGGER.error("Unable to complete alert processing", e);
			throw new IllegalStateException("Monitoring alert processing failed", e);
		}
	}
	/**
	 * Processes one recovered issue.
	 */
	private void processRecovery(String stateKey)
	throws Exception {
		LOGGER.info("Recovery detected : {}", stateKey);
		/*
		 * Get ActiveState before removing it.
		 *
		 * The historical event requires:
		 *
		 * firstDetected
		 * lastSeen
		 */
		ActiveState activeState = stateProcessor.getStateManager().getActiveState(stateKey);
		if(activeState == null) {
			LOGGER.warn("Recovery detected, but " + "ActiveState was not found : {}", stateKey);
			return;
		}
		/*
		 * Create the existing recovery event.
		 *
		 * Expected:
		 *
		 * alertType    = RECOVERED
		 * severity     = INFO
		 * currentState = RESOLVED
		 */
		AlertInfo recovery = stateProcessor.createRecoveryFromKey(stateKey);
		/*
		 * Create the completed historical record.
		 */
		RecoveredIssue historyRecord = createHistoryRecord(stateKey, activeState, recovery);
		/*
		 * ===================================
		 * SAVE MYSQL HISTORY
		 * ===================================
		 *
		 * Save history before removing the
		 * active state. This ensures that the
		 * original firstDetected and lastSeen
		 * values are preserved.
		 */
		historyManager.saveRecoveredIssue(historyRecord);
		LOGGER.info("Recovery history saved in MySQL : {}", stateKey);
		/*
		 * ===================================
		 * WRITE RECOVERY JSON
		 * ===================================
		 */
		alertFileWriter.writeAlert(recovery);
		LOGGER.info("Recovery JSON created : {}", stateKey);
		/*
		 * ===================================
		 * REMOVE ACTIVE ISSUE
		 * ===================================
		 *
		 * Remove only after:
		 *
		 * 1. MySQL insert succeeds.
		 * 2. Recovery JSON is written.
		 */
		stateProcessor.clearAlert(stateKey);
		LOGGER.info("Recovered issue removed " + "from active state : {}", stateKey);
	}
	/**
	 * Builds the completed historical-event model.
	 */
	private RecoveredIssue createHistoryRecord(String stateKey, ActiveState activeState, AlertInfo recovery)
	throws Exception {
		if(activeState == null) {
			throw new IllegalArgumentException("ActiveState cannot be null for key: " + stateKey);
		}
		if(recovery == null) {
			throw new IllegalArgumentException("Recovery AlertInfo cannot be null for key: " + stateKey);
		}
		String originalAlertType = extractOriginalAlertType(recovery.getMessage());
		String originalSeverity = getOriginalSeverity(originalAlertType);
		long durationSeconds = calculateDurationSeconds(activeState.getFirstDetected(), recovery.getTimestamp());
		RecoveredIssue history = new RecoveredIssue();
		history.setLab(recovery.getLabName());
		history.setBand(recovery.getBand());
		history.setChannel(recovery.getChannel());
		history.setAlertType(originalAlertType);
		history.setSeverity(originalSeverity);
		history.setFirstDetected(activeState.getFirstDetected());
		history.setLastSeen(activeState.getLastSeen());
		history.setRecoveredAt(recovery.getTimestamp());
		history.setDurationSeconds(durationSeconds);
		history.setFinalState("RESOLVED");
		LOGGER.info("Historical event created : " + "Key={} | " + "Lab={} | " + "Band={} | " + "Channel={} | " + "Alert={} | " + "FirstDetected={} | " + "LastSeen={} | " + "RecoveredAt={} | " + "Duration={} seconds", stateKey, history.getLab(), history.getBand(), history.getChannel(), history.getAlertType(), history.getFirstDetected(), history.getLastSeen(), history.getRecoveredAt(), history.getDurationSeconds());
		return history;
	}
	/**
	 * Calculates completed issue duration:
	 *
	 * recoveredAt - firstDetected
	 */
	private long calculateDurationSeconds(String firstDetected, String recoveredAt)
	throws Exception {
		if(firstDetected == null || firstDetected.trim().isEmpty()) {
			throw new IllegalArgumentException("firstDetected cannot be empty");
		}
		if(recoveredAt == null || recoveredAt.trim().isEmpty()) {
			throw new IllegalArgumentException("recoveredAt cannot be empty");
		}
		SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT);
		formatter.setLenient(false);
		Date startedDate = formatter.parse(firstDetected);
		Date recoveredDate = formatter.parse(recoveredAt);
		long durationMillis = recoveredDate.getTime() - startedDate.getTime();
		if(durationMillis < 0L) {
			LOGGER.warn("Negative recovery duration calculated " + "| firstDetected={} " + "| recoveredAt={}", firstDetected, recoveredAt);
			return 0L;
		}
		return durationMillis / 1000L;
	}
	/**
	 * Extracts the original issue type from the
	 * recovery message.
	 *
	 * Examples:
	 *
	 * CONGESTED RESOLVED
	 *     -> CONGESTED
	 *
	 * STALE_UPDATE RESOLVED
	 *     -> STALE_UPDATE
	 *
	 * 42_STALE_UPDATE RESOLVED
	 *     -> STALE_UPDATE
	 */
	private String extractOriginalAlertType(String recoveryMessage) {
		if(recoveryMessage == null || recoveryMessage.trim().isEmpty()) {
			return "UNKNOWN";
		}
		String cleanMessage = recoveryMessage.trim();
		String resolvedSuffix = " RESOLVED";
		if(cleanMessage.endsWith(resolvedSuffix)) {
			cleanMessage = cleanMessage.substring(0, cleanMessage.length() - resolvedSuffix.length());
		}
		/*
		 * Compatibility with an older message:
		 *
		 * 42_STALE_UPDATE
		 */
		int firstUnderscore = cleanMessage.indexOf('_');
		if(firstUnderscore > 0) {
			String possibleChannel = cleanMessage.substring(0, firstUnderscore);
			if(isNumeric(possibleChannel)) {
				cleanMessage = cleanMessage.substring(firstUnderscore + 1);
			}
		}
		return cleanMessage;
	}
	/**
	 * Returns the severity of the original issue.
	 *
	 * The RECOVERED event itself has INFO
	 * severity, but history stores the original
	 * issue severity.
	 */
	private String getOriginalSeverity(String alertType) {
		if("CONGESTED".equalsIgnoreCase(alertType) || "UNKNOWN_STATE".equalsIgnoreCase(alertType) || "CHANNEL_MISSING".equalsIgnoreCase(alertType) || "PAGE_DOWN".equalsIgnoreCase(alertType)) {
			return "CRITICAL";
		}
		if("STALE_UPDATE".equalsIgnoreCase(alertType)) {
			return "WARNING";
		}
		return "INFO";
	}
	private boolean isNumeric(String value) {
		if(value == null || value.trim().isEmpty()) {
			return false;
		}
		try {
			Integer.parseInt(value);
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}
	public AlertStateProcessor getStateProcessor() {
		return stateProcessor;
	}
}