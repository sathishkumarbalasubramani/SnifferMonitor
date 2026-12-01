package com.sniffer.state;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.apache.logging.log4j.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.util.LoggerUtil;

public class ChannelBaselineManager {
	
	private static final Logger LOGGER = LoggerUtil.getLogger(ChannelBaselineManager.class);

	private static final String BASELINE_FILE = "state/channelBaseline.json";
	private ObjectMapper mapper = new ObjectMapper();
	private Map<String, Set<String>> baselineMap = new HashMap<String, Set<String>>();

	public ChannelBaselineManager() {
		load();
	}

	private void load() {
		try {
			File file = new File(BASELINE_FILE);
			if (!file.exists() || file.length() == 0) {
				return;
			}
			baselineMap = mapper.readValue(file, new TypeReference<Map<String, Set<String>>>() {
			});
		} catch (Exception e) {
			LOGGER.error("ChannelBaselineManager error in load : {}", e);
		}
	}

	public void save() {
		try {
			File file = new File(BASELINE_FILE);
			if (!file.getParentFile().exists()) {
				file.getParentFile().mkdirs();
			}
			mapper.writerWithDefaultPrettyPrinter().writeValue(file, baselineMap);
		} catch (Exception e) {
			LOGGER.error("ChannelBaselineManager error in save : {}", e);
		}
	}

	public Set<String> getBaseline(String lab) {
		return baselineMap.get(lab);
	}

	public void createBaseline(String lab, Set<String> channels) {
		baselineMap.put(lab, channels);
	}

	public boolean baselineExists(String lab) {
		return baselineMap.containsKey(lab);
	}
}