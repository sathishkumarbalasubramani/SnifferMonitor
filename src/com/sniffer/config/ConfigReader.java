package com.sniffer.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

import org.apache.logging.log4j.Logger;

import com.sniffer.util.LoggerUtil;

public class ConfigReader {

	private static final Logger LOGGER = LoggerUtil.getLogger(ConfigReader.class);
    private static final Properties properties = new Properties();

    static {
        try {
            FileInputStream fis = new FileInputStream("C:/Users/Automation/eclipse-workspace/DEV/SnifferMonitorSmart/config/monitor.properties");
            properties.load(fis);
            fis.close();
        } catch (IOException e) {
        	LOGGER.error("Failed to monitor.properties {}", e);
            e.printStackTrace();
        }
    }

    public static String getProperty(String key) {
        return properties.getProperty(key);
    }

    public static int getIntProperty(String key) {

        String value = properties.getProperty(key);

        if (value == null || value.trim().isEmpty()) {
            return 0;
        }

        return Integer.parseInt(value.trim());
    }

    public static long getLongProperty(String key) {

        String value = properties.getProperty(key);

        if (value == null || value.trim().isEmpty()) {
            return 0L;
        }

        return Long.parseLong(value.trim());
    }
}