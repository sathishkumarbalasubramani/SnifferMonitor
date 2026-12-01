package com.sniffer.main;

import com.sniffer.config.ConfigReader;
import com.sniffer.util.HttpUtil;

public class TestHttp {

    public static void main(String[] args) {

        try {

            String html =
                    HttpUtil.downloadPage(
                            ConfigReader.getProperty("lab2.url"));

            System.out.println("HTML Length : "
                    + html.length());

            System.out.println(
                    html.substring(
                            0,
                            Math.min(500, html.length())));

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}