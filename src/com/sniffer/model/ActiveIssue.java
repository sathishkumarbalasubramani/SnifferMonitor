package com.sniffer.model;

public class ActiveIssue {
	private String lab;
	private String band;
	private String channel;
	private String status;
	private String severity;
	private String firstDetected;
	private String lastSeen;
	private long durationSeconds;
	public ActiveIssue() {}
	public ActiveIssue(String lab, String band, String channel, String status, String severity, String firstDetected, String lastSeen, long durationSeconds) {
		this.lab = lab;
		this.band = band;
		this.channel = channel;
		this.status = status;
		this.severity = severity;
		this.firstDetected = firstDetected;
		this.lastSeen = lastSeen;
		this.durationSeconds = durationSeconds;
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
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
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
	public long getDurationSeconds() {
		return durationSeconds;
	}
	public void setDurationSeconds(long durationSeconds) {
		this.durationSeconds = durationSeconds;
	}
	@Override
	public String toString() {
		return "ActiveIssue [lab=" + lab + ", band=" + band + ", channel=" + channel + ", status=" + status + ", severity=" + severity + ", firstDetected=" + firstDetected + ", lastSeen=" + lastSeen + ", durationSeconds=" + durationSeconds + "]";
	}
}