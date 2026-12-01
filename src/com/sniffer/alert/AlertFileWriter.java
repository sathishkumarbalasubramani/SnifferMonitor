package com.sniffer.alert;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

//import org.apache.logging.log4j.Logger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.config.ConfigReader;
import com.sniffer.model.AlertInfo;
//import com.sniffer.util.LoggerUtil;

public class AlertFileWriter {

//	private static final Logger LOGGER = LoggerUtil.getLogger(AlertFileWriter.class);

	private static final ObjectMapper mapper = new ObjectMapper();

	public File writeAlert(AlertInfo alert) throws Exception {

		String alertFolder = ConfigReader.getProperty("alert.folder");
		File folder = new File(alertFolder);
		
		if (!folder.exists()) {
			folder.mkdirs();
		}
		
		String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
		String fileName = alert.getAlertType() + "_" + alert.getLabName() + "_" + alert.getChannel() + "_" + timestamp+ ".json";

		File alertFile = new File(folder, fileName);
		mapper.writerWithDefaultPrettyPrinter().writeValue(alertFile, alert);

		// LOGGER.info("Alert file created : {}", alertFile.getAbsolutePath());

		return alertFile;
	}
}
