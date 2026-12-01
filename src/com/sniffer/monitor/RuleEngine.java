package com.sniffer.monitor;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.Logger;

import com.sniffer.config.ConfigReader;
import com.sniffer.constants.AlertType;
import com.sniffer.model.AlertInfo;
import com.sniffer.model.ChannelInfo;
import com.sniffer.util.CommonUtil;
import com.sniffer.util.LoggerUtil;

public class RuleEngine {
	
	private static final Logger LOGGER = LoggerUtil.getLogger(RuleEngine.class);
	private CommonUtil commonUtil = new CommonUtil();

	public List<AlertInfo> evaluate(List<ChannelInfo> channels) {

		List<AlertInfo> alerts = new ArrayList<AlertInfo>();
		int staleMinutes = ConfigReader.getIntProperty("stale.minutes");

		for (ChannelInfo channel : channels) {
			checkUnknown(channel, alerts);
			checkCongested(channel, alerts);
			checkStale(channel, alerts, staleMinutes);
		}
		return alerts;
	}

	private void checkUnknown(ChannelInfo channel, List<AlertInfo> alerts) {

		if ("UNKNOWN".equalsIgnoreCase(channel.getState())) {
			AlertInfo alert = createAlert(AlertType.UNKNOWN_STATE, "CRITICAL", channel, "Channel state is UNKNOWN");
			alert.setCurrentState("ACTIVE");
			alerts.add(alert);
		}
	}

	private void checkCongested(ChannelInfo channel, List<AlertInfo> alerts) {

		if ("CONGESTED".equalsIgnoreCase(channel.getState())) {
			AlertInfo alert = createAlert(AlertType.CONGESTED, "WARNING", channel, "Channel is CONGESTED");
			alert.setCurrentState("ACTIVE");
			alerts.add(alert);
		}
	}

	private void checkStale(ChannelInfo channel, List<AlertInfo> alerts, int staleMinutes) {

		try {
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			Date lastUpdate = sdf.parse(channel.getLastUpdate());
			Date now = new Date();
			long diffMillis = now.getTime() - lastUpdate.getTime();
			long diffMinutes = diffMillis / (60 * 1000);

			if (diffMinutes > staleMinutes) {
				AlertInfo alert = createAlert(AlertType.STALE_UPDATE, "WARNING", channel,
						"Last update older than " + staleMinutes + " minutes");
				alert.setCurrentState("ACTIVE");
				alerts.add(alert);
			}
		} catch (Exception e) {
			LOGGER.error("Unable to parse date for channel {}" , channel.getChannel(), e);			
		}
	}

	private AlertInfo createAlert(String type, String severity, ChannelInfo channel, String message) {

		AlertInfo alert = new AlertInfo();
		alert.setTimestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
		alert.setAlertType(type);
		alert.setSeverity(severity);
		alert.setLabName(commonUtil.getDisplayLabName(channel.getLabName()));
		alert.setBand(commonUtil.getBand(channel.getLabName()));
		alert.setChannel(channel.getChannel());
		alert.setMessage(message);
		return alert;
	}
}