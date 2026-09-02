package com.sniffer.state;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.apache.logging.log4j.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.config.ConfigReader;
import com.sniffer.util.LoggerUtil;

public class StateManager {
	
	private static final Logger LOGGER = LoggerUtil.getLogger(StateManager.class);
	private static final ObjectMapper mapper = new ObjectMapper();
	private Map<String, String> stateMap = new HashMap<String, String>();

	public StateManager() {
		load();
	}

	private void load() {
	    String stateFile = ConfigReader.getProperty("state.file");
	    if (stateFile == null || stateFile.trim().isEmpty()) {
	        LOGGER.info("State file path is not configured.");
	        return;
	    }
	    File file = new File(stateFile);
	    if (!file.exists() || file.length() == 0) {
	    	LOGGER.error("State file does not exist or is empty: {}" , stateFile);
	        return;
	    }
	    try {
	        stateMap = mapper.readValue(file, new TypeReference<Map<String, String>>() {});
	    } catch (IOException e) {
	    	LOGGER.error("Failed to load state file: {}", e);
	    }
	}

	public void save() {
		try {
			String stateFile = ConfigReader.getProperty("state.file");
			File file = new File(stateFile);
			if (!file.getParentFile().exists()) {
				file.getParentFile().mkdirs();
			}
			mapper.writerWithDefaultPrettyPrinter().writeValue(file, stateMap);
		} catch (Exception e) {
			LOGGER.error("StateManager error : {}", e);
		}
	}

	public String getPreviousState(String key) {
		return stateMap.get(key);
	}

	public void updateState(String key, String currentState) {
		stateMap.put(key, currentState);
	}
	
	public boolean containsKey(String key) {
		return stateMap.containsKey(key);
	}
	
	public void removeState(String key) {
	    stateMap.remove(key);
	}
	
	public Map<String, String> getStateMap() {
	    return stateMap;
	}
	
	public java.util.Set<String> getKeys() {
	    return stateMap.keySet();
	}
}