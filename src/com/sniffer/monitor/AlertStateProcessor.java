package com.sniffer.monitor;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Set;

import com.sniffer.constants.AlertType;
import com.sniffer.model.AlertInfo;
import com.sniffer.state.StateManager;

public class AlertStateProcessor {

	private StateManager stateManager;

	public AlertStateProcessor() {
		stateManager = new StateManager();
	}

	public boolean shouldCreateAlert(AlertInfo alert) {
		String key = buildKey(alert);
		String previous = stateManager.getPreviousState(key);
		if (previous == null) {
			stateManager.updateState(key, "ACTIVE");
			return true;
		}
		return false;
	}

	public String buildKey(AlertInfo alert) {
		return alert.getLabName() + "_" + alert.getChannel() + "_" + alert.getAlertType();
	}

	public AlertInfo createRecoveryFromKey(String key) {
		AlertInfo recovery = new AlertInfo();
		recovery.setTimestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
		recovery.setAlertType(AlertType.RECOVERED);
		recovery.setSeverity("INFO");

		String[] parts = key.split("_");

		if (parts.length >= 3) {
			recovery.setLabName(parts[0]);
			recovery.setChannel(parts[1]);

			StringBuilder originalAlert = new StringBuilder();

			for (int i = 2; i < parts.length; i++) {
				if (i > 2) {
					originalAlert.append("_");
				}
				originalAlert.append(parts[i]);
			}
			recovery.setMessage(originalAlert.toString() + " RESOLVED");
		} else {
			recovery.setMessage("ALERT RESOLVED");
		}
		return recovery;
	}

	public void clearAlert(String key) {
		stateManager.removeState(key);
	}

	public Set<String> getActiveAlerts() {
		return stateManager.getKeys();
	}

	public boolean isActive(String key) {
		return stateManager.containsKey(key);
	}

	public StateManager getStateManager() {
		return stateManager;
	}
}