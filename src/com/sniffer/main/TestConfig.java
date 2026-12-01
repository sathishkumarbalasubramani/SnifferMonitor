package com.sniffer.main;

import com.sniffer.config.ConfigReader;

public class TestConfig {

    public static void main(String[] args) {

        System.out.println(
                ConfigReader.getProperty("lab2.url"));

        System.out.println(
                ConfigReader.getIntProperty("stale.minutes"));
    }
}