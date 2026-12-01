package com.sniffer.main;

import com.sniffer.alert.AlertFileWriter;
import com.sniffer.model.AlertInfo;

public class TestAlertWriter {

	public static void main(String[] args) {

		try {

			AlertInfo alert = new AlertInfo();

			alert.setTimestamp("2026-08-04 16:20:00");
			alert.setAlertType("CONGESTED");
			alert.setSeverity("WARNING");
			alert.setLabName("LAB2");
			alert.setChannel("14");
			alert.setMessage("Channel is congested");

			AlertFileWriter writer = new AlertFileWriter();
			writer.writeAlert(alert);

		} catch (Exception e) {

			e.printStackTrace();
		}
	}
}