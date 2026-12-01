package com.sniffer.monitor;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Set;
import com.sniffer.constants.AlertType;
import com.sniffer.model.AlertInfo;
import com.sniffer.state.StateManager;

public class AlertStateProcessor {
	private final StateManager stateManager;
	public AlertStateProcessor() {
		stateManager = new StateManager();
	}
	/**
	 * Build the unique state key.
	 *
	 * Examples:
	 *
	 * LAB2-2_4GHz_11_CONGESTED
	 * LAB4-2_4GHz_26_STALE_UPDATE
	 * LAB2-868MHz_45_UNKNOWN_STATE
	 */
//	public String buildKey(AlertInfo alert) {
//		return alert.getLabName() + "_" + alert.getChannel() + "_" + alert.getAlertType();
//	}
	
	public String buildKey(AlertInfo alert) {
		String labName = alert.getLabName();
		String band = alert.getBand();
		String stateLabName;
		if("2.4GHz".equalsIgnoreCase(band)) {
			stateLabName = labName + "-2_4GHz";
		} else if("868MHz".equalsIgnoreCase(band)) {
			stateLabName = labName + "-868MHz";
		} else {
			stateLabName = labName;
		}
		return stateLabName + "_" + alert.getChannel() + "_" + alert.getAlertType();
	}
	/**
	 * Determine whether a new alert file
	 * should be created.
	 *
	 * markActive() now performs both:
	 *
	 * NEW ISSUE:
	 * firstDetected = NOW
	 * lastSeen      = NOW
	 *
	 * EXISTING ISSUE:
	 * firstDetected = unchanged
	 * lastSeen      = NOW
	 *
	 * Return:
	 * true  = new issue
	 * false = existing issue
	 */
	public boolean shouldCreateAlert(AlertInfo alert) {
		String key = buildKey(alert);
		return stateManager.markActive(key);
	}
	/**
	 * Return all currently active state keys.
	 *
	 * MonitoringCoordinator uses this
	 * during recovery detection.
	 */
	public Set < String > getActiveAlerts() {
		return stateManager.getKeys();
	}
	/**
	 * Remove a resolved issue from
	 * active state.
	 */
	public void clearAlert(String key) {
		stateManager.removeState(key);
	}
	/**
	 * Used by MonitoringCoordinator
	 * when persisting state.json.
	 */
	public StateManager getStateManager() {
		return stateManager;
	}
	/**
	 * Create a RECOVERED alert from
	 * an existing state key.
	 *
	 * IMPORTANT:
	 *
	 * We do NOT use split("_") because
	 * values such as:
	 *
	 * LAB2-2_4GHz
	 * STALE_UPDATE
	 * UNKNOWN_STATE
	 *
	 * already contain underscores.
	 */
	public AlertInfo createRecoveryFromKey(String key) {
		AlertInfo recovery = new AlertInfo();
		recovery.setTimestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
		recovery.setSeverity("INFO");
		recovery.setAlertType(AlertType.RECOVERED);
		recovery.setCurrentState("RESOLVED");
		try {
			String labName = null;
			String band = null;
			String remaining = null;
			/*
			 * Identify LAB + BAND.
			 */
			if(key.startsWith("LAB2-2_4GHz_")) {
				labName = "LAB2";
				band = "2.4GHz";
				remaining = key.substring("LAB2-2_4GHz_".length());
			} else if(key.startsWith("LAB4-2_4GHz_")) {
				labName = "LAB4";
				band = "2.4GHz";
				remaining = key.substring("LAB4-2_4GHz_".length());
			} else if(key.startsWith("LAB2-868MHz_")) {
				labName = "LAB2";
				band = "868MHz";
				remaining = key.substring("LAB2-868MHz_".length());
			} else {
				throw new IllegalArgumentException("Unknown LAB/Band format : " + key);
			}
			/*
			 * remaining examples:
			 *
			 * 11_CONGESTED
			 *
			 * 26_STALE_UPDATE
			 *
			 * 45_UNKNOWN_STATE
			 */
			int firstUnderscore = remaining.indexOf('_');
			if(firstUnderscore < 0) {
				throw new IllegalArgumentException("Unable to identify " + "channel/status : " + remaining);
			}
			String channel = remaining.substring(0, firstUnderscore);
			String originalAlertType = remaining.substring(firstUnderscore + 1);
			recovery.setLabName(labName);
			recovery.setBand(band);
			recovery.setChannel(channel);
			recovery.setMessage(originalAlertType + " RESOLVED");
		} catch (Exception e) {
			System.err.println("Unable to parse recovery key : " + key);
			e.printStackTrace();
			recovery.setMessage("ALERT RESOLVED");
		}
		return recovery;
	}
}