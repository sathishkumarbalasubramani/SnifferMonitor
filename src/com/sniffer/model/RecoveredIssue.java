package com.sniffer.model;

public class RecoveredIssue {
	private long id;
	private String lab;
	private String band;
	private String channel;
	private String alertType;
	private String severity;
	private String firstDetected;
	private String lastSeen;
	private String recoveredAt;
	private long durationSeconds;
	private String finalState;
	public RecoveredIssue() {}
	public RecoveredIssue(String lab, String band, String channel, String alertType, String severity, String firstDetected, String lastSeen, String recoveredAt, long durationSeconds, String finalState) {
		this.lab = lab;
		this.band = band;
		this.channel = channel;
		this.alertType = alertType;
		this.severity = severity;
		this.firstDetected = firstDetected;
		this.lastSeen = lastSeen;
		this.recoveredAt = recoveredAt;
		this.durationSeconds = durationSeconds;
		this.finalState = finalState;
	}
	public long getId() {
		return id;
	}
	public void setId(long id) {
		this.id = id;
	}
	public String getLab() {
		return lab;
	}
	public void setLab(String lab) {
		this.lab = lab;
	}
	public String getBand() {
		return band;
	}
	public void setBand(String band) {
		this.band = band;
	}
	public String getChannel() {
		return channel;
	}
	public void setChannel(String channel) {
		this.channel = channel;
	}
	public String getAlertType() {
		return alertType;
	}
	public void setAlertType(String alertType) {
		this.alertType = alertType;
	}
	public String getSeverity() {
		return severity;
	}
	public void setSeverity(String severity) {
		this.severity = severity;
	}
	public String getFirstDetected() {
		return firstDetected;
	}
	public void setFirstDetected(String firstDetected) {
		this.firstDetected = firstDetected;
	}
	public String getLastSeen() {
		return lastSeen;
	}
	public void setLastSeen(String lastSeen) {
		this.lastSeen = lastSeen;
	}
	public String getRecoveredAt() {
		return recoveredAt;
	}
	public void setRecoveredAt(String recoveredAt) {
		this.recoveredAt = recoveredAt;
	}
	public long getDurationSeconds() {
		return durationSeconds;
	}
	public void setDurationSeconds(long durationSeconds) {
		this.durationSeconds = durationSeconds;
	}
	public String getFinalState() {
		return finalState;
	}
	public void setFinalState(String finalState) {
		this.finalState = finalState;
	}
	@Override
	public String toString() {
		return "RecoveredIssue [" + "id=" + id + ", lab=" + lab + ", band=" + band + ", channel=" + channel + ", alertType=" + alertType + ", severity=" + severity + ", firstDetected=" + firstDetected + ", lastSeen=" + lastSeen + ", recoveredAt=" + recoveredAt + ", durationSeconds=" + durationSeconds + ", finalState=" + finalState + "]";
	}
}