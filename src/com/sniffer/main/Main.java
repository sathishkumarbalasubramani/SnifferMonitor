package com.sniffer.main;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.Logger;

import com.sniffer.util.LoggerUtil;

public class Main {

	private static final Logger LOGGER = LoggerUtil.getLogger(Main.class);

	public static void main(String[] args) {

		try {
			LOGGER.info("================Sniffer Monitor Started================");

			ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
			scheduler.scheduleWithFixedDelay(new MonitorJob(), 0, 5, TimeUnit.MINUTES);

			LOGGER.info("Monitoring Scheduler Started");

			// Keep JVM alive
			Thread.currentThread().join();
			
		} catch (Exception e) {
			LOGGER.error("Fatal Error", e);
		}
	}
}