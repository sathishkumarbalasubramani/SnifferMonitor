package com.sniffer.main;

import java.io.File;

import com.sniffer.sftp.SftpUploader;

public class TestSftp {

    public static void main(String[] args) {

        try {

            File source = new File(
                "\\\\arqiva.local\\vdi\\smartvdi_profiles\\ARQIVA.S.Balasubramani\\Desktop\\SnifferMonitorSmart\\alerts"
            );

            SftpUploader uploader = new SftpUploader();
            uploader.upload(source);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}