package com.sniffer.sftp;

import java.io.File;
import java.io.FileInputStream;
import java.util.Properties;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.sniffer.config.ConfigReader;

public class SftpUploader {

    public void upload(File source) throws Exception {

        String host = ConfigReader.getProperty("sftp.host");
        int port = Integer.parseInt(ConfigReader.getProperty("sftp.port"));
        String user = ConfigReader.getProperty("sftp.user");
        String password = ConfigReader.getProperty("sftp.password");
        String remoteDir = ConfigReader.getProperty("sftp.remote.dir");

        Session session = null;
        Channel channel = null;
        ChannelSftp sftp = null;

        try {

            System.out.println();
            System.out.println("=================================");
            System.out.println("Starting SFTP Upload");
            System.out.println("=================================");
            System.out.println("Host       : " + host);
            System.out.println("Port       : " + port);
            System.out.println("User       : " + user);
            System.out.println("Remote Dir : " + remoteDir);
            System.out.println("Local Path : " + source.getAbsolutePath());

            if (!source.exists()) {
                throw new Exception("Source path does not exist: "
                        + source.getAbsolutePath());
            }

            JSch jsch = new JSch();

            session = jsch.getSession(user, host, port);
            session.setPassword(password);

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);

            System.out.println("Connecting Session...");
            session.connect(30000);

            System.out.println("Session Connected Successfully");

            channel = session.openChannel("sftp");
            channel.connect(30000);

            sftp = (ChannelSftp) channel;

            System.out.println("SFTP Channel Connected");

            sftp.cd(remoteDir);

            System.out.println("Changed to Remote Directory : "
                    + sftp.pwd());

            // Upload Single File
            if (source.isFile()) {

                uploadFile(sftp, source);

            }
            // Upload All Files From Directory
            else if (source.isDirectory()) {

                File[] files = source.listFiles();

                if (files == null || files.length == 0) {
                    System.out.println("Directory is empty : "
                            + source.getAbsolutePath());
                    return;
                }

                for (File file : files) {

                    if (file.isFile()) {
                        uploadFile(sftp, file);
                    }
                }
            }

            System.out.println("=================================");
            System.out.println("SFTP Upload Completed");
            System.out.println("=================================");

        } catch (Exception e) {

            System.out.println("SFTP Upload Failed");
            System.out.println("Exception Class : "
                    + e.getClass().getName());
            System.out.println("Message         : "
                    + e.getMessage());

            e.printStackTrace();

            throw e;

        } finally {

            try {
                if (sftp != null) {
                    sftp.exit();
                }
            } catch (Exception e) {
            }

            try {
                if (channel != null) {
                    channel.disconnect();
                }
            } catch (Exception e) {
            }

            try {
                if (session != null) {
                    session.disconnect();
                }
            } catch (Exception e) {
            }

            System.out.println("SFTP Connection Closed");
        }
    }

    private void uploadFile(ChannelSftp sftp, File file)
            throws Exception {

        FileInputStream fis = null;

        try {

            System.out.println("Uploading : "
                    + file.getAbsolutePath());

            fis = new FileInputStream(file);

            sftp.put(fis, file.getName());

            System.out.println("Uploaded Successfully : "
                    + file.getName());

        } finally {

            if (fis != null) {
                fis.close();
            }
        }
    }
}
