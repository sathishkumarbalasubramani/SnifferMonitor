package com.sniffer.parser;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.Logger;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.sniffer.model.ChannelInfo;
import com.sniffer.util.CommonUtil;
import com.sniffer.util.LoggerUtil;

public class SnifferParser {
	
	private static final Logger LOGGER = LoggerUtil.getLogger(SnifferParser.class);
	private CommonUtil commonUtil = new CommonUtil();

	public List<ChannelInfo> parse(String html, String labName) {
		List<ChannelInfo> channelList = new ArrayList<ChannelInfo>();
		try {
			Document document = Jsoup.parse(html);
			Elements rows = document.select("table tr");
			boolean headerSkipped = false;
			for (Element row : rows) {
				if (!headerSkipped) {
					headerSkipped = true;
					continue;
				}

				Elements cols = row.select("td");
				if (cols.size() < 6) {
					continue;
				}

				ChannelInfo info = new ChannelInfo();

				info.setLabName(labName);
				String channel = cols.get(0).text();
				channel = channel.replace("Channel", "").trim();
				info.setChannel(channel);
				info.setBand(commonUtil.getBand(labName));
				info.setLastUpdate(cols.get(1).text());

				try {
					info.setMode(Double.parseDouble(cols.get(2).text()));
				} catch (Exception e) {
					info.setMode(0);
				}

				try {
					info.setRate80pps(Double.parseDouble(cols.get(3).text()));
				} catch (Exception e) {
					info.setRate80pps(0);
				}

				try {
					info.setRate100pps(Double.parseDouble(cols.get(4).text()));
				} catch (Exception e) {
					info.setRate100pps(0);
				}

				info.setState(cols.get(5).text());

				channelList.add(info);
			}

		} catch (Exception e) {
			LOGGER.error("Sniffer Parser error {}", e);
		}

		return channelList;
	}
}