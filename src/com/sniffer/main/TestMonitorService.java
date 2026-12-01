package com.sniffer.main;

import com.sniffer.config.ConfigReader;
import com.sniffer.service.MonitorService;

public class TestMonitorService {

    public static void main(String[] args) {

        MonitorService service =
                new MonitorService();

        service.monitor(
                ConfigReader.getProperty("lab2.url"),
                "LAB2");
    }
}