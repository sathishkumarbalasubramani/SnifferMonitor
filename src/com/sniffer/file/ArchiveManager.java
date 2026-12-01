package com.sniffer.file;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import org.apache.logging.log4j.Logger;

import com.sniffer.util.LoggerUtil;

public class ArchiveManager {

	private static final Logger LOGGER = LoggerUtil.getLogger(ArchiveManager.class);

	public void archive(File alertFolder) throws Exception {

		File archiveFolder = new File(alertFolder, "archive");

		if (!archiveFolder.exists()) {

			archiveFolder.mkdirs();
		}

		File[] files = alertFolder.listFiles();

		if (files == null) {

			return;
		}

		for (File file : files) {

			if (!file.isFile()) {
				continue;
			}

			File target = new File(archiveFolder, file.getName());

			Files.move(file.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);

			LOGGER.info("Archived : {}", target.getAbsolutePath());
		}
	}
}