package com.sniffer.main;

import java.util.List;

import com.sniffer.config.ConfigReader;
import com.sniffer.model.ChannelInfo;
import com.sniffer.parser.SnifferParser;
import com.sniffer.util.HttpUtil;

public class TestParser {

    public static void main(String[] args) {

        try {

            String html = HttpUtil.downloadPage(
                    ConfigReader.getProperty("lab2.url"));

            SnifferParser parser = new SnifferParser();

            List<ChannelInfo> channels =
                    parser.parse(html, "LAB2");

            System.out.println("Rows Found : "
                    + channels.size());

            for (ChannelInfo channel : channels) {

                System.out.println(channel);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}