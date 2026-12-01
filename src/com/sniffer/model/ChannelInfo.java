package com.sniffer.model;

public class ChannelInfo {

    private String labName;
    private String band; 
    private String channel;
    private String lastUpdate;
    private double mode;
    private double rate80pps;
    private double rate100pps;
    private String state;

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

    public String getLastUpdate() {
        return lastUpdate;
    }

    public void setLastUpdate(String lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public double getMode() {
        return mode;
    }

    public void setMode(double mode) {
        this.mode = mode;
    }

    public double getRate80pps() {
        return rate80pps;
    }

    public void setRate80pps(double rate80pps) {
        this.rate80pps = rate80pps;
    }

    public double getRate100pps() {
        return rate100pps;
    }

    public void setRate100pps(double rate100pps) {
        this.rate100pps = rate100pps;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    @Override
    public String toString() {
        return "ChannelInfo{" +
                "labName='" + labName + '\'' +
                ", band='" + band + '\'' +
                ", channel='" + channel + '\'' +
                ", lastUpdate='" + lastUpdate + '\'' +
                ", mode=" + mode +
                ", rate80pps=" + rate80pps +
                ", rate100pps=" + rate100pps +
                ", state='" + state + '\'' +
                '}';
    }
}