package com.sniffer.state;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.apache.logging.log4j.Logger;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.sniffer.config.ConfigReader;
import com.sniffer.model.ActiveState;
import com.sniffer.util.LoggerUtil;

public class StateManager {
	private static final Logger LOGGER = LoggerUtil.getLogger(StateManager.class);
	private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
	private static final String ACTIVE = "ACTIVE";
	private final ObjectMapper mapper;
	private final File stateFile;
	private final Map < String, ActiveState > states;
	public StateManager() {
		mapper = new ObjectMapper();
		mapper.enable(SerializationFeature.INDENT_OUTPUT);
		String stateFilePath = ConfigReader.getProperty("state.file");
		if(stateFilePath == null || stateFilePath.trim().isEmpty()) {
			throw new IllegalStateException("state.file property is not configured");
		}
		stateFile = new File(stateFilePath);
		states = new LinkedHashMap < String, ActiveState > ();
		load();
	}
	/**
	 * Loads the enhanced state.json.
	 *
	 * Expected format:
	 *
	 * {
	 *   "LAB2-2_4GHz_11_CONGESTED": {
	 *     "state": "ACTIVE",
	 *     "firstDetected": "2026-11-17 14:32:15",
	 *     "lastSeen": "2026-11-17 19:08:03"
	 *   }
	 * }
	 */
	private synchronized void load() {
		if(!stateFile.exists()) {
			LOGGER.info("state.json does not exist. " + "A new state file will be created.");
			return;
		}
		if(stateFile.length() == 0) {
			LOGGER.warn("state.json is empty. " + "Starting with empty active state.");
			return;
		}
		try {
			Map < String, ActiveState > loadedStates = mapper.readValue(stateFile, new TypeReference < Map < String, ActiveState >> () {});
			if(loadedStates != null) {
				states.clear();
				states.putAll(loadedStates);
			}
			LOGGER.info("Loaded {} active issue(s) " + "from state.json", states.size());
		} catch (Exception e) {
			LOGGER.error("Unable to load state.json : {}", stateFile.getAbsolutePath(), e);
			throw new IllegalStateException("Unable to load state.json", e);
		}
	}
	/**
	 * Adds a newly detected issue or refreshes
	 * lastSeen for an issue that is still active.
	 *
	 * For a new issue:
	 * firstDetected = current time
	 * lastSeen      = current time
	 *
	 * For an existing issue:
	 * firstDetected remains unchanged
	 * lastSeen is updated
	 */
	public synchronized boolean markActive(String key) {
		validateKey(key);
		String currentTimestamp = getCurrentTimestamp();
		ActiveState activeState = states.get(key);
		if(activeState == null) {
			activeState = new ActiveState(ACTIVE, currentTimestamp, currentTimestamp);
			states.put(key, activeState);
			LOGGER.info("New active issue recorded : {} " + "| firstDetected={} " + "| lastSeen={}", key, currentTimestamp, currentTimestamp);
			return true;
		}
		/*
		 * Existing issue.
		 *
		 * Do not change firstDetected.
		 * Update only lastSeen.
		 */
		activeState.setState(ACTIVE);
		activeState.setLastSeen(currentTimestamp);
		LOGGER.debug("Existing active issue refreshed : {} " + "| firstDetected={} " + "| lastSeen={}", key, activeState.getFirstDetected(), activeState.getLastSeen());
		return false;
	}
	/**
	 * Compatibility method for the existing code.
	 *
	 * Existing calls such as:
	 *
	 * updateState(key, "ACTIVE")
	 *
	 * can continue to work.
	 */
	public synchronized void updateState(String key, String state) {
		validateKey(key);
		if(ACTIVE.equalsIgnoreCase(state)) {
			markActive(key);
			return;
		}
		String currentTimestamp = getCurrentTimestamp();
		ActiveState activeState = states.get(key);
		if(activeState == null) {
			activeState = new ActiveState(state, currentTimestamp, currentTimestamp);
			states.put(key, activeState);
		} else {
			activeState.setState(state);
			activeState.setLastSeen(currentTimestamp);
		}
	}
	/**
	 * Returns true when the issue is already active.
	 */
	public synchronized boolean isActive(String key) {
		ActiveState activeState = states.get(key);
		return activeState != null && ACTIVE.equalsIgnoreCase(activeState.getState());
	}
	/**
	 * Compatibility method for existing duplicate
	 * suppression logic.
	 */
	public synchronized String getPreviousState(String key) {
		ActiveState activeState = states.get(key);
		if(activeState == null) {
			return null;
		}
		return activeState.getState();
	}
	/**
	 * Returns the complete timestamp information
	 * for a particular active issue.
	 */
	public synchronized ActiveState getActiveState(String key) {
		return states.get(key);
	}
	/**
	 * Returns a safe copy of all active-state keys.
	 *
	 * Used by recovery detection to determine
	 * whether a previously active key disappeared
	 * from the current monitoring results.
	 */
	public synchronized Set < String > getKeys() {
		return new LinkedHashSet < String > (states.keySet());
	}
	/**
	 * Optional compatibility alias.
	 */
	public synchronized boolean containsKey(String key) {
		return states.containsKey(key);
	}
	/**
	 * Removes a recovered issue from active state.
	 */
	public synchronized void removeState(String key) {
		ActiveState removedState = states.remove(key);
		if(removedState != null) {
			LOGGER.info("Active issue removed after recovery : {} " + "| firstDetected={} " + "| lastSeen={}", key, removedState.getFirstDetected(), removedState.getLastSeen());
		}
	}
	/**
	 * Optional compatibility alias.
	 */
	public synchronized void remove(String key) {
		removeState(key);
	}
	/**
	 * Returns a safe copy for consumers that need
	 * to inspect all active-state records.
	 */
	public synchronized Map < String, ActiveState > getAllStates() {
		return new LinkedHashMap < String, ActiveState > (states);
	}
	/**
	 * Saves the enhanced active-state structure.
	 */
	public synchronized void save() {
		try {
			File parentFolder = stateFile.getParentFile();
			if(parentFolder != null && !parentFolder.exists()) {
				boolean created = parentFolder.mkdirs();
				LOGGER.info("State folder created : {}", created);
			}
			mapper.writeValue(stateFile, states);
			LOGGER.info("state.json saved successfully " + "| Active Issues : {} " + "| Path : {}", states.size(), stateFile.getAbsolutePath());
		} catch (Exception e) {
			LOGGER.error("Unable to save state.json : {}", stateFile.getAbsolutePath(), e);
			throw new IllegalStateException("Unable to save state.json", e);
		}
	}
	public synchronized int size() {
		return states.size();
	}
	public synchronized boolean isEmpty() {
		return states.isEmpty();
	}
	private String getCurrentTimestamp() {
		return new SimpleDateFormat(DATE_FORMAT).format(new Date());
	}
	private void validateKey(String key) {
		if(key == null || key.trim().isEmpty()) {
			throw new IllegalArgumentException("State key cannot be null or empty");
		}
	}
}