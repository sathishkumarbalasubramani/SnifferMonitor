package com.sniffer.monitor;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.logging.log4j.Logger;

import com.sniffer.constants.AlertType;
import com.sniffer.model.AlertInfo;
import com.sniffer.model.ChannelInfo;
import com.sniffer.state.ChannelBaselineManager;
import com.sniffer.util.CommonUtil;
import com.sniffer.util.LoggerUtil;

public class ChannelMissingDetector {
	
	private static final Logger LOGGER = LoggerUtil.getLogger(ChannelMissingDetector.class);
	
	private CommonUtil commonUtil = new CommonUtil();
	private ChannelBaselineManager manager = new ChannelBaselineManager();

	public List<AlertInfo> detect(String labName, List<ChannelInfo> channels) {

		List<AlertInfo> alerts = new ArrayList<AlertInfo>();
		Set<String> currentChannels = new HashSet<String>();

		for (ChannelInfo channel : channels) {
			currentChannels.add(channel.getChannel());
		}

		if (!manager.baselineExists(labName)) {
			manager.createBaseline(labName, currentChannels);
			manager.save();

			LOGGER.info("Baseline created for {}" , labName);

			return alerts;
		}

		Set<String> baseline = manager.getBaseline(labName);

		for (String expectedChannel : baseline) {
			if (!currentChannels.contains(expectedChannel)) {

				AlertInfo alert = new AlertInfo();

				alert.setTimestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
				alert.setAlertType(AlertType.CHANNEL_MISSING);
				alert.setSeverity("CRITICAL");
				alert.setLabName(commonUtil.getDisplayLabName(labName));
				alert.setChannel(expectedChannel);
				alert.setMessage("Channel missing from page");
				alerts.add(alert);
			}
		}

		return alerts;
	}
}
