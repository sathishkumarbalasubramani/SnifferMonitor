package com.sniffer.service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.Logger;

import com.sniffer.constants.AlertType;
import com.sniffer.model.AlertInfo;
import com.sniffer.model.ChannelInfo;
import com.sniffer.monitor.ChannelMissingDetector;
import com.sniffer.monitor.RuleEngine;
import com.sniffer.parser.SnifferParser;
import com.sniffer.util.CommonUtil;
import com.sniffer.util.HttpUtil;
import com.sniffer.util.LoggerUtil;

public class MonitorService {

	private static final Logger LOGGER = LoggerUtil.getLogger(MonitorService.class);

	private SnifferParser parser;
	private RuleEngine ruleEngine;
	private ChannelMissingDetector missingDetector;
	private CommonUtil commonUtil;

	public MonitorService() {

		parser = new SnifferParser();
		ruleEngine = new RuleEngine();
		missingDetector = new ChannelMissingDetector();
	}

	public List<AlertInfo> monitor(String url, String labName) {
		List<AlertInfo> alerts = new ArrayList<AlertInfo>();
		try {

			LOGGER.info("Checking : {}" , labName);
			LOGGER.info("URL : {}" , url);

			String html = HttpUtil.downloadPage(url);
			List<ChannelInfo> channels = parser.parse(html, labName);
			
			LOGGER.info("Channels Found : {}" , channels.size());

			// Existing Rule Engine Alerts
			alerts.addAll(ruleEngine.evaluate(channels));

			// Missing Channel Alerts
			alerts.addAll(missingDetector.detect(labName, channels));

			LOGGER.info("Alerts Found : {}" , alerts.size());
			
		} catch (Exception e) {
			
			LOGGER.info("Failed to monitor : {}" , labName, e);
			
			AlertInfo pageDown = createPageDownAlert(labName, url);
			alerts.add(pageDown);
		}
		return alerts;
	}

	private AlertInfo createPageDownAlert(String labName, String url) {

		AlertInfo alert = new AlertInfo();
		alert.setTimestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
		alert.setAlertType(AlertType.PAGE_DOWN);
		alert.setSeverity("CRITICAL");
		alert.setLabName(commonUtil.getDisplayLabName(labName));
		alert.setChannel("N/A");
		alert.setMessage("Unable to access URL : " + url);
		alert.setCurrentState("ACTIVE");
		return alert;
	}

}