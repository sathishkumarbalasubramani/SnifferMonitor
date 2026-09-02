package com.sniffer.main;

import java.util.List;

import com.sniffer.config.ConfigReader;
import com.sniffer.model.AlertInfo;
import com.sniffer.model.ChannelInfo;
import com.sniffer.monitor.RuleEngine;
import com.sniffer.parser.SnifferParser;
import com.sniffer.util.HttpUtil;

public class TestRuleEngine {

    public static void main(String[] args) {

        try {

            String html =
                    HttpUtil.downloadPage(
                            ConfigReader.getProperty("lab2.url"));

            SnifferParser parser =
                    new SnifferParser();

            List<ChannelInfo> channels =
                    parser.parse(html, "LAB2");

            RuleEngine ruleEngine =
                    new RuleEngine();

            List<AlertInfo> alerts =
                    ruleEngine.evaluate(channels);

            System.out.println(
                    "Alerts Found : "
                            + alerts.size());

            for (AlertInfo alert : alerts) {

                System.out.println(alert);
            }

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}