package com.sniffer.main;
import java.sql.Connection;
import com.sniffer.db.DatabaseConnection;

public class TestDatabaseConnection {
	public static void main(String[] args) {
		try (Connection connection = DatabaseConnection.getConnection()) {
			System.out.println("====================================");
			System.out.println("MYSQL CONNECTION TEST");
			System.out.println("====================================");
			System.out.println("Connected : " + !connection.isClosed());
			System.out.println("Database  : " + connection.getCatalog());
			System.out.println("====================================");
		} catch (Exception e) {
			System.out.println("MYSQL CONNECTION FAILED");
			e.printStackTrace();
		}
	}
}