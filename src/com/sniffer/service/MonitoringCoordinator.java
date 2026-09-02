package com.sniffer.service;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.logging.log4j.Logger;

import com.sniffer.alert.AlertFileWriter;
import com.sniffer.config.ConfigReader;
import com.sniffer.file.ArchiveManager;
import com.sniffer.model.AlertInfo;
import com.sniffer.monitor.AlertStateProcessor;
import com.sniffer.sftp.SftpUploader;
import com.sniffer.util.LoggerUtil;

public class MonitoringCoordinator {

	private static final Logger LOGGER = LoggerUtil.getLogger(MonitoringCoordinator.class);

	private AlertStateProcessor processor;
	private AlertFileWriter writer;
	private SftpUploader uploader;
	private ArchiveManager archiveManager;

	public MonitoringCoordinator() {
		processor = new AlertStateProcessor();
		writer = new AlertFileWriter();
		uploader = new SftpUploader();
		archiveManager = new ArchiveManager();
	}

	public void processAlerts(List<AlertInfo> allAlerts) throws Exception {
		LOGGER.info("=========== Processing Alerts ===========");

		Set<String> currentRunKeys = new HashSet<String>();
		boolean alertGenerated = false;

		// Process New Alerts
		for (AlertInfo alert : allAlerts) {
			String key = processor.buildKey(alert);
			currentRunKeys.add(key);

			if (processor.shouldCreateAlert(alert)) {
				LOGGER.info("NEW ALERT : {}", alert);
				File generatedFile = writer.writeAlert(alert);
				LOGGER.info("Alert File Generated : {}", generatedFile.getAbsolutePath());
				alertGenerated = true;
			}
		}

		// Process Recoveries
		boolean recoveryGenerated = detectRecoveries(currentRunKeys);
		if (recoveryGenerated) {
			alertGenerated = true;
		}

		// Save State
		processor.getStateManager().save();

		// Upload only when files are generated
		if (alertGenerated) {
			uploadAndArchiveAlerts();
		} else {
			LOGGER.info("No new alerts or recoveries. Skipping SFTP upload.");
		}
		LOGGER.info("Alert Processing Completed");
	}

	private boolean detectRecoveries(Set<String> currentRunKeys) throws Exception {
		boolean recoveryGenerated = false;
		Set<String> previousKeys = new HashSet<String>(processor.getActiveAlerts());

		for (String oldKey : previousKeys) {
			if (!currentRunKeys.contains(oldKey)) {
				AlertInfo recovery = processor.createRecoveryFromKey(oldKey);
				LOGGER.info("RECOVERED : {}", recovery);
				File generatedFile = writer.writeAlert(recovery);
				LOGGER.info("Recovery File Generated : {}", generatedFile.getAbsolutePath());
				processor.clearAlert(oldKey);
				recoveryGenerated = true;
			}
		}
		return recoveryGenerated;
	}

	private void uploadAndArchiveAlerts() {
		try {
			String alertFolder = ConfigReader.getProperty("alert.folder");
			File folder = new File(alertFolder);
			LOGGER.info("Starting SFTP Upload for Folder : {}", folder.getAbsolutePath());
			uploader.upload(folder);
			LOGGER.info("SFTP Upload Completed Successfully");
			archiveManager.archive(folder);
			LOGGER.info("Files Archived Successfully");
		} catch (Exception e) {
			LOGGER.error("SFTP Upload / Archive Failed", e);
		}
	}
}