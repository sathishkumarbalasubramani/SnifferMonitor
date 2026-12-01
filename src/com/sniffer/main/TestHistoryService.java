package com.sniffer.main;
import java.util.List;
import com.sniffer.model.RecoveredIssue;
import com.sniffer.service.HistoryService;

public class TestHistoryService {
	public static void main(String[] args) {
		try {
			HistoryService service = new HistoryService();
			List < RecoveredIssue > history = service.getHistory();
			System.out.println("======================================");
			System.out.println("HISTORICAL EVENTS TEST");
			System.out.println("======================================");
			System.out.println("Records Found : " + history.size());
			for(RecoveredIssue issue: history) {
				System.out.println();
				System.out.println("Lab            : " + issue.getLab());
				System.out.println("Band           : " + issue.getBand());
				System.out.println("Channel        : " + issue.getChannel());
				System.out.println("Issue          : " + issue.getAlertType());
				System.out.println("Severity       : " + issue.getSeverity());
				System.out.println("Started        : " + issue.getFirstDetected());
				System.out.println("Last Seen      : " + issue.getLastSeen());
				System.out.println("Recovered      : " + issue.getRecoveredAt());
				System.out.println("Duration (sec) : " + issue.getDurationSeconds());
				System.out.println("State          : " + issue.getFinalState());
				System.out.println("--------------------------------------");
			}
		} catch (Exception e) {
			System.out.println("HISTORY SERVICE TEST FAILED");
			e.printStackTrace();
		}
	}
}