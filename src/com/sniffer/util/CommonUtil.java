package com.sniffer.util;

public class CommonUtil {
	
	public String getDisplayLabName(String labName) {
	    switch (labName) {
	        case "LAB2":
	            return "LAB2-2_4GHz";
	        case "SUBGHZ":
	            return "LAB2-868MHz";
	        case "LAB4":
	        	return "LAB4-2_4GHz";
	        default:
	            return labName;
	    }
	}
	
	public String getBand(String labName) {
	    switch (labName) {
	        case "LAB2":
	        	return "2.4GHz";
	        case "LAB4":
	            return "2.4GHz";
	        case "SUBGHZ":
	            return "868MHz";
	        default:
	            return "Unknown";
	    }
	}

}
