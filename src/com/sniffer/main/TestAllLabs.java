package com.sniffer.main;

import com.sniffer.config.ConfigReader;
import com.sniffer.service.MonitorService;

public class TestAllLabs {

    public static void main(String[] args) {

        try {

            MonitorService service =
                    new MonitorService();

            service.monitor(
                    ConfigReader.getProperty("lab2.url"),
                    "LAB2");

            service.monitor(
                    ConfigReader.getProperty("lab4.url"),
                    "LAB4");

            service.monitor(
                    ConfigReader.getProperty("subghz.url"),
                    "SUBGHZ");

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}