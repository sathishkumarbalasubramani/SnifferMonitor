package com.sniffer.model;

public class AlertInfo {

    private String timestamp;
    private String severity;
    private String alertType;
    private String labName;
    private String band;
    private String channel;
    private String message;
    private String currentState;

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getAlertType() {
        return alertType;
    }

    public void setAlertType(String alertType) {
        this.alertType = alertType;
    }

    public String getLabName() {
        return labName;
    }

    public void setLabName(String labName) {
        this.labName = labName;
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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getCurrentState() {
        return currentState;
    }

    public void setCurrentState(String currentState) {
        this.currentState = currentState;
    }

    @Override
    public String toString() {

        return "AlertInfo [timestamp=" + timestamp
                + ", severity=" + severity
                + ", alertType=" + alertType
                + ", labName=" + labName
                + ", band=" + band
                + ", channel=" + channel
                + ", message=" + message
                + ", currentState=" + currentState
                + "]";
    }
}