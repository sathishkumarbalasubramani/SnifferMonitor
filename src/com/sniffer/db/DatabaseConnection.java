package com.sniffer.db;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import com.sniffer.config.ConfigReader;

public final class DatabaseConnection {
	
	private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";
	
	static {
		try {
			Class.forName(MYSQL_DRIVER);
			System.out.println("MySQL JDBC driver loaded successfully.");
		} catch (ClassNotFoundException e) {
			throw new ExceptionInInitializerError("MySQL JDBC driver not found. " + "Ensure mysql-connector-java-8.0.22.jar " + "is available in WEB-INF/lib. Cause: " + e.getMessage());
		}
	}
	
	private DatabaseConnection() {}
	
	public static Connection getConnection() throws SQLException {
		
		String url = ConfigReader.getProperty("db.url");
		String username = ConfigReader.getProperty("db.username");
		String password = ConfigReader.getProperty("db.password");
		if(url == null || url.trim().isEmpty()) {
			throw new IllegalStateException("db.url is not configured");
		}
		if(username == null || username.trim().isEmpty()) {
			throw new IllegalStateException("db.username is not configured");
		}
		if(password == null) {
			throw new IllegalStateException("db.password is not configured");
		}
		return DriverManager.getConnection(url, username, password);
	}
}