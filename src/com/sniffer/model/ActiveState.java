package com.sniffer.model;
public class ActiveState {
	private String state;
	private String firstDetected;
	private String lastSeen;
	public ActiveState() {}
	public ActiveState(String state, String firstDetected, String lastSeen) {
		this.state = state;
		this.firstDetected = firstDetected;
		this.lastSeen = lastSeen;
	}
	public String getState() {
		return state;
	}
	public void setState(String state) {
		this.state = state;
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
	@Override
	public String toString() {
		return "ActiveState [state=" + state + ", firstDetected=" + firstDetected + ", lastSeen=" + lastSeen + "]";
	}
}