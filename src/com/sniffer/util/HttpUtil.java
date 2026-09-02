package com.sniffer.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class HttpUtil {

	private static final int CONNECT_TIMEOUT = 10000;
	private static final int READ_TIMEOUT = 10000;

	public static String downloadPage(String urlString) throws Exception {

		StringBuilder response = new StringBuilder();

		URL url = new URL(urlString);

		HttpURLConnection connection = (HttpURLConnection) url.openConnection();

		connection.setRequestMethod("GET");
		connection.setConnectTimeout(CONNECT_TIMEOUT);
		connection.setReadTimeout(READ_TIMEOUT);

		int responseCode = connection.getResponseCode();

		if (responseCode != 200) {
			throw new RuntimeException("HTTP Error : " + responseCode);
		}

		BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));

		String line;

		while ((line = reader.readLine()) != null) {
			response.append(line).append("\n");
		}

		reader.close();

		return response.toString();
	}
}