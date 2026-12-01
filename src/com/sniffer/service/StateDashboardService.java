package com.sniffer.service;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.model.ActiveIssue;
import com.sniffer.model.ActiveState;

public class StateDashboardService {
	private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
	/*
	 * Use the same physical state.json that
	 * the monitoring JAR updates.
	 *
	 * Change this only if your deployment
	 * location is different.
	 */
	private static final String STATE_FILE_PATH = "C:/Users/Automation/eclipse-workspace/DEV/SnifferMonitorSmart/state/state.json";
	private final ObjectMapper mapper;
	public StateDashboardService() {
		mapper = new ObjectMapper();
	}
	public List < ActiveIssue > getActiveIssues()
	throws Exception {
		File stateFile = new File(STATE_FILE_PATH);
		List < ActiveIssue > issues = new ArrayList < ActiveIssue > ();
		if(!stateFile.exists()) {
			System.out.println("Dashboard state file not found : " + stateFile.getAbsolutePath());
			return issues;
		}
		if(stateFile.length() == 0) {
			System.out.println("Dashboard state file is empty : " + stateFile.getAbsolutePath());
			return issues;
		}
		Map < String, ActiveState > states = mapper.readValue(stateFile, new TypeReference < LinkedHashMap < String, ActiveState >> () {});
		if(states == null || states.isEmpty()) {
			return issues;
		}
		for(Map.Entry < String, ActiveState > entry: states.entrySet()) {
			ActiveState activeState = entry.getValue();
			if(activeState == null) {
				continue;
			}
			if(!"ACTIVE".equalsIgnoreCase(activeState.getState())) {
				continue;
			}
			ActiveIssue issue = parseStateKey(entry.getKey(), activeState);
			if(issue != null) {
				issues.add(issue);
			}
		}
		sortIssues(issues);
		return issues;
	}
	private ActiveIssue parseStateKey(String key, ActiveState activeState) {
		if(key == null || key.trim().isEmpty()) {
			return null;
		}
		String lab;
		String band;
		String remaining;
		/*
		 * Example:
		 *
		 * LAB2-2_4GHz_11_CONGESTED
		 */
		if(key.startsWith("LAB2-2_4GHz_")) {
			lab = "LAB2";
			band = "2.4GHz";
			remaining = key.substring("LAB2-2_4GHz_".length());
			/*
			 * Example:
			 *
			 * LAB4-2_4GHz_26_STALE_UPDATE
			 */
		} else if(key.startsWith("LAB4-2_4GHz_")) {
			lab = "LAB4";
			band = "2.4GHz";
			remaining = key.substring("LAB4-2_4GHz_".length());
			/*
			 * Example:
			 *
			 * LAB2-868MHz_45_UNKNOWN_STATE
			 */
		} else if(key.startsWith("LAB2-868MHz_")) {
			lab = "LAB2";
			band = "868MHz";
			remaining = key.substring("LAB2-868MHz_".length());
		} else {
			System.out.println("Unknown dashboard state key : " + key);
			return null;
		}
		/*
		 * remaining examples:
		 *
		 * 11_CONGESTED
		 * 26_STALE_UPDATE
		 * 45_UNKNOWN_STATE
		 */
		int firstUnderscore = remaining.indexOf('_');
		if(firstUnderscore < 0) {
			System.out.println("Unable to parse dashboard key : " + key);
			return null;
		}
		String channel = remaining.substring(0, firstUnderscore);
		String status = remaining.substring(firstUnderscore + 1);
		String severity = getSeverity(status);
		long durationSeconds = calculateDurationSeconds(activeState.getFirstDetected());
		return new ActiveIssue(lab, band, channel, status, severity, activeState.getFirstDetected(), activeState.getLastSeen(), durationSeconds);
	}
	private String getSeverity(String status) {
		if("UNKNOWN_STATE".equalsIgnoreCase(status) || "CHANNEL_MISSING".equalsIgnoreCase(status) || "PAGE_DOWN".equalsIgnoreCase(status)) {
			return "CRITICAL";
		}
		if("CONGESTED".equalsIgnoreCase(status) || "STALE_UPDATE".equalsIgnoreCase(status)) {
			return "WARNING";
		}
		return "INFO";
	}
	private long calculateDurationSeconds(String firstDetected) {
		if(firstDetected == null || firstDetected.trim().isEmpty()) {
			return 0L;
		}
		try {
			SimpleDateFormat formatter = new SimpleDateFormat(DATE_FORMAT);
			formatter.setLenient(false);
			Date detectedDate = formatter.parse(firstDetected);
			long durationMillis = System.currentTimeMillis() - detectedDate.getTime();
			if(durationMillis < 0) {
				return 0L;
			}
			return durationMillis / 1000L;
		} catch (Exception e) {
			System.out.println("Unable to calculate duration " + "from firstDetected : " + firstDetected);
			e.printStackTrace();
			return 0L;
		}
	}
	private void sortIssues(List < ActiveIssue > issues) {
		Collections.sort(issues, new Comparator < ActiveIssue > () {
			@Override
			public int compare(ActiveIssue first, ActiveIssue second) {
				int labCompare = safeValue(first.getLab()).compareTo(safeValue(second.getLab()));
				if(labCompare != 0) {
					return labCompare;
				}
				int bandCompare = safeValue(first.getBand()).compareTo(safeValue(second.getBand()));
				if(bandCompare != 0) {
					return bandCompare;
				}
				int channelCompare = compareChannels(first.getChannel(), second.getChannel());
				if(channelCompare != 0) {
					return channelCompare;
				}
				return safeValue(first.getStatus()).compareTo(safeValue(second.getStatus()));
			}
		});
	}
	private int compareChannels(String first, String second) {
		try {
			return Integer.compare(Integer.parseInt(first), Integer.parseInt(second));
		} catch (Exception e) {
			return safeValue(first).compareTo(safeValue(second));
		}
	}
	private String safeValue(String value) {
		return value == null ? "" : value;
	}
}