package com.sniffer.main;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.Logger;

import com.sniffer.config.ConfigReader;
import com.sniffer.model.AlertInfo;
import com.sniffer.service.MonitorService;
import com.sniffer.service.MonitoringCoordinator;
import com.sniffer.util.LoggerUtil;

public class MonitorJob implements Runnable {

	private static final Logger LOGGER = LoggerUtil.getLogger(MonitorJob.class);

	@Override
	public void run() {

		try {
			LOGGER.info("============================================================Monitoring Cycle Started============================================================");

			MonitorService monitorService = new MonitorService();
			List<AlertInfo> allAlerts = new ArrayList<AlertInfo>();

			allAlerts.addAll(monitorService.monitor(ConfigReader.getProperty("lab2.url"), "LAB2"));
			allAlerts.addAll(monitorService.monitor(ConfigReader.getProperty("lab4.url"), "LAB4"));
			allAlerts.addAll(monitorService.monitor(ConfigReader.getProperty("subghz.url"), "SUBGHZ"));

			LOGGER.info("Total Alerts Collected : {}", allAlerts.size());

			MonitoringCoordinator coordinator = new MonitoringCoordinator();
			coordinator.processAlerts(allAlerts);

			LOGGER.info("============================================================Monitoring Cycle Completed===========================================================");
		} catch (Exception e) {
			LOGGER.error("Monitoring Cycle Failed", e);
		}
	}
}