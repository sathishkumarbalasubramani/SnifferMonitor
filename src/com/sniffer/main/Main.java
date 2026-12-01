package com.sniffer.main;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.Logger;

//import com.sniffer.dashboard.DashboardController;
import com.sniffer.util.LoggerUtil;

public class Main {

	private static final Logger LOGGER = LoggerUtil.getLogger(Main.class);

	public static void main(String[] args) {

		try {
			/*
	         * Start dashboard only once
	         */
//	        DashboardController dashboard = new DashboardController(5555);
//	        dashboard.startDashboard();

//	        LOGGER.info("Dashboard started on port 5555");

	        /*
	         * Existing monitoring scheduler
	         */
			ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
			scheduler.scheduleWithFixedDelay(new MonitorJob(), 0, 2, TimeUnit.MINUTES);

			// Keep JVM alive
			Thread.currentThread().join();
			
		} catch (Exception e) {
			LOGGER.error("Fatal Error", e);
		}
	}
}