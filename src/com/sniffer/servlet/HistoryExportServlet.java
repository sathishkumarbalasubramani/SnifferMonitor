package com.sniffer.servlet;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sniffer.model.RecoveredIssue;
import com.sniffer.service.HistoryService;

@WebServlet("/api/history/export")
public class HistoryExportServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Color NAVY = new Color(15, 48, 91);
	private static final Color HEADER_BLUE = new Color(29, 71, 127);
	private static final Color LIGHT_BLUE = new Color(241, 247, 255);
	private static final Color LIGHT_ROW = new Color(248, 250, 252);
	private static final Color BORDER = new Color(218, 226, 237);
	private static final Color TEXT = new Color(43, 55, 75);
	private static final Color MUTED = new Color(99, 115, 139);
	private static final Color GREEN = new Color(6, 118, 71);
	private static final Color RED = new Color(180, 35, 24);
	private static final Color AMBER = new Color(181, 71, 8);
	private static final float LEFT_MARGIN = 30.0f;
	private static final float RIGHT_MARGIN = 30.0f;
	private static final float BOTTOM_MARGIN = 38.0f;
	private static final float ROW_HEIGHT = 21.0f;
	private static final float HEADER_ROW_HEIGHT = 24.0f;
	private static final PDFont REGULAR_FONT = PDType1Font.HELVETICA;
	private static final PDFont BOLD_FONT = PDType1Font.HELVETICA_BOLD;
	/*
	 * Landscape A4 usable width is approximately:
	 *
	 * 841.89 - 30 - 30 = 781.89 points
	 */
	private static final float[] COLUMN_WIDTHS = {
		54.0f, // Lab
		54.0f, // Band
		57.0f, // Channel
		108.0f, // Issue
		67.0f, // Severity
		112.0f, // Started
		112.0f, // Recovered
		61.0f, // Duration
		72.0f // State
	};
	private static final String[] COLUMN_HEADERS = {
		"LAB",
		"BAND",
		"CHANNEL",
		"ISSUE",
		"SEVERITY",
		"STARTED",
		"RECOVERED",
		"DURATION",
		"STATE"
	};
	private HistoryService historyService;
	private ObjectMapper mapper;
	@Override
	public void init()
	throws ServletException {
		historyService = new HistoryService();
		mapper = new ObjectMapper();
	}
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
	throws ServletException,
	IOException {
		try {
			String format = cleanParameter(request.getParameter("format"));
			if(format == null) {
				format = "csv";
			}
			if(!"csv".equalsIgnoreCase(format) && !"pdf".equalsIgnoreCase(format)) {
				throw new IllegalArgumentException("Unsupported export format: " + format + ". Supported formats: csv, pdf");
			}
			/*
			 * Same filters as Historical Events Records.
			 */
			String from = cleanParameter(request.getParameter("from"));
			String to = cleanParameter(request.getParameter("to"));
			String lab = cleanParameter(request.getParameter("lab"));
			String channel = cleanParameter(request.getParameter("channel"));
			String issue = cleanParameter(request.getParameter("issue"));
			/*
			 * Retrieve every matching record,
			 * not only the current 50-row page.
			 */
			List < RecoveredIssue > records = historyService.getHistoryForExport(from, to, lab, channel, issue);
			if("pdf".equalsIgnoreCase(format)) {
				writePdf(response, records, from, to, lab, channel, issue);
			} else {
				writeCsv(response, records);
			}
		} catch (IllegalArgumentException e) {
			/*
			 * Do not attempt to replace the response
			 * if PDF/CSV bytes have already started.
			 */
			if(!response.isCommitted()) {
				response.reset();
				response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
				writeJsonError(response, e.getMessage());
			}
		} catch (Exception e) {
			e.printStackTrace();
			if(!response.isCommitted()) {
				response.reset();
				response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
				writeJsonError(response, "Unable to export historical events");
			}
		}
	}
	/* =====================================================
	   CSV EXPORT
	   ===================================================== */
	private void writeCsv(HttpServletResponse response, List < RecoveredIssue > records)
	throws IOException {
		String fileName = "sniffer-history-" + createFileTimestamp() + ".csv";
		response.reset();
		response.setStatus(HttpServletResponse.SC_OK);
		response.setContentType("text/csv");
		response.setCharacterEncoding("UTF-8");
		response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
		setNoCacheHeaders(response);
		PrintWriter writer = response.getWriter();
		/*
		 * UTF-8 BOM helps Microsoft Excel
		 * correctly identify UTF-8.
		 */
		writer.write('\ufeff');
		writer.println("Lab," + "Band," + "Channel," + "Issue," + "Severity," + "Started," + "Last Confirmed," + "Recovered," + "Duration Seconds," + "Duration," + "State");
		for(RecoveredIssue issue: records) {
			writer.print(csv(issue.getLab()));
			writer.print(",");
			writer.print(csv(issue.getBand()));
			writer.print(",");
			writer.print(csv(formatChannel(issue.getChannel())));
			writer.print(",");
			writer.print(csv(issue.getAlertType()));
			writer.print(",");
			writer.print(csv(issue.getSeverity()));
			writer.print(",");
			writer.print(csv(issue.getFirstDetected()));
			writer.print(",");
			writer.print(csv(issue.getLastSeen()));
			writer.print(",");
			writer.print(csv(issue.getRecoveredAt()));
			writer.print(",");
			writer.print(issue.getDurationSeconds());
			writer.print(",");
			writer.print(csv(formatDuration(issue.getDurationSeconds())));
			writer.print(",");
			writer.println(csv(issue.getFinalState()));
		}
		writer.flush();
	}
	/* =====================================================
	   PDF EXPORT
	   ===================================================== */
	private void writePdf(HttpServletResponse response, List < RecoveredIssue > records, String from, String to, String lab, String channel, String issueFilter)
	throws IOException {
		String fileName = "sniffer-history-" + createFileTimestamp() + ".pdf";
		response.reset();
		response.setStatus(HttpServletResponse.SC_OK);
		response.setContentType("application/pdf");
		response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
		setNoCacheHeaders(response);
		try (PDDocument document = new PDDocument()) {
			int pageNumber = 1;
			PdfPageContext context = createPdfPage(document, pageNumber, true, records.size(), from, to, lab, channel, issueFilter);
			int rowIndex = 0;
			for(RecoveredIssue record: records) {
				/*
				 * Start a new page when the next row
				 * would overlap the page footer.
				 */
				if(context.getCurrentY() - ROW_HEIGHT < BOTTOM_MARGIN) {
					context.close();
					pageNumber++;
					context = createPdfPage(document, pageNumber, false, records.size(), from, to, lab, channel, issueFilter);
				}
				drawPdfRecordRow(context, record, rowIndex);
				context.setCurrentY(context.getCurrentY() - ROW_HEIGHT);
				rowIndex++;
			}
			context.close();
			try (OutputStream outputStream = response.getOutputStream()) {
				document.save(outputStream);
				outputStream.flush();
			}
		}
	}
	/**
	 * Creates a landscape A4 page.
	 *
	 * The first page includes full filter details.
	 * Additional pages include a compact continuation header.
	 */
	private PdfPageContext createPdfPage(PDDocument document, int pageNumber, boolean firstPage, int totalRecords, String from, String to, String lab, String channel, String issueFilter)
	throws IOException {
		PDPage page = new PDPage(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
		document.addPage(page);
		PDPageContentStream content = new PDPageContentStream(document, page);
		float pageWidth = page.getMediaBox().getWidth();
		float pageHeight = page.getMediaBox().getHeight();
		/*
		 * Premium navy report header.
		 */
		content.setNonStrokingColor(NAVY);
		content.addRect(0, pageHeight - 74.0f, pageWidth, 74.0f);
		content.fill();
		drawText(content, "SNIFFER FARM MONITORING", BOLD_FONT, 9.0f, Color.WHITE, LEFT_MARGIN, pageHeight - 27.0f);
		drawText(content, firstPage ? "Historical Events Report" : "Historical Events Report - Continued", BOLD_FONT, 19.0f, Color.WHITE, LEFT_MARGIN, pageHeight - 50.0f);
		drawRightAlignedText(content, "Page " + pageNumber, REGULAR_FONT, 9.0f, new Color(220, 234, 252), pageWidth - RIGHT_MARGIN, pageHeight - 46.0f);
		float currentY;
		if(firstPage) {
			currentY = pageHeight - 98.0f;
			drawText(content, "Generated", BOLD_FONT, 8.0f, MUTED, LEFT_MARGIN, currentY);
			drawText(content, createDisplayTimestamp(), REGULAR_FONT, 9.0f, TEXT, LEFT_MARGIN + 65.0f, currentY);
			drawText(content, "Matching records", BOLD_FONT, 8.0f, MUTED, LEFT_MARGIN + 250.0f, currentY);
			drawText(content, String.valueOf(totalRecords), BOLD_FONT, 10.0f, NAVY, LEFT_MARGIN + 345.0f, currentY);
			currentY -= 22.0f;
			/*
			 * Filter summary container.
			 */
			content.setNonStrokingColor(LIGHT_BLUE);
			content.setStrokingColor(BORDER);
			content.addRect(LEFT_MARGIN, currentY - 55.0f, pageWidth - LEFT_MARGIN - RIGHT_MARGIN, 62.0f);
			content.fillAndStroke();
			drawText(content, "FILTERS", BOLD_FONT, 8.0f, HEADER_BLUE, LEFT_MARGIN + 10.0f, currentY - 9.0f);
			drawFilterValue(content, "From", displayFilter(from, "All dates"), LEFT_MARGIN + 10.0f, currentY - 26.0f);
			drawFilterValue(content, "To", displayFilter(to, "All dates"), LEFT_MARGIN + 195.0f, currentY - 26.0f);
			drawFilterValue(content, "Lab", displayFilter(lab, "All Labs"), LEFT_MARGIN + 380.0f, currentY - 26.0f);
			drawFilterValue(content, "Channel", displayChannelFilter(channel), LEFT_MARGIN + 500.0f, currentY - 26.0f);
			drawFilterValue(content, "Issue", formatIssueName(displayFilter(issueFilter, "All Issues")), LEFT_MARGIN + 625.0f, currentY - 26.0f);
			currentY -= 78.0f;
		} else {
			currentY = pageHeight - 94.0f;
			drawText(content, "Total matching records: " + totalRecords, REGULAR_FONT, 8.5f, MUTED, LEFT_MARGIN, currentY);
			currentY -= 20.0f;
		}
		drawPdfTableHeader(content, currentY);
		currentY -= HEADER_ROW_HEIGHT;
		return new PdfPageContext(content, currentY);
	}
	private void drawPdfTableHeader(PDPageContentStream content, float topY)
	throws IOException {
		float totalWidth = getTotalTableWidth();
		content.setNonStrokingColor(HEADER_BLUE);
		content.addRect(LEFT_MARGIN, topY - HEADER_ROW_HEIGHT, totalWidth, HEADER_ROW_HEIGHT);
		content.fill();
		float currentX = LEFT_MARGIN;
		for(int index = 0; index < COLUMN_HEADERS.length; index++) {
			drawCellText(content, COLUMN_HEADERS[index], BOLD_FONT, 7.2f, Color.WHITE, currentX, topY, COLUMN_WIDTHS[index]);
			currentX += COLUMN_WIDTHS[index];
		}
	}
	private void drawPdfRecordRow(PdfPageContext context, RecoveredIssue event, int rowIndex)
	throws IOException {
		PDPageContentStream content = context.getContent();
		float topY = context.getCurrentY();
		float totalWidth = getTotalTableWidth();
		Color background = rowIndex % 2 == 0 ? Color.WHITE : LIGHT_ROW;
		content.setNonStrokingColor(background);
		content.setStrokingColor(BORDER);
		content.addRect(LEFT_MARGIN, topY - ROW_HEIGHT, totalWidth, ROW_HEIGHT);
		content.fillAndStroke();
		String[] values = {
			safePdfText(event.getLab()),
			safePdfText(event.getBand()),
			formatChannel(event.getChannel()),
			formatIssueName(event.getAlertType()),
			safePdfText(event.getSeverity()),
			formatPdfTimestamp(event.getFirstDetected()),
			formatPdfTimestamp(event.getRecoveredAt()),
			formatDuration(event.getDurationSeconds()),
			safePdfText(event.getFinalState())
		};
		float currentX = LEFT_MARGIN;
		for(int index = 0; index < values.length; index++) {
			Color color = getPdfColumnColor(index, event);
			PDFont font = index == 0 || index == 3 || index == 8 ? BOLD_FONT : REGULAR_FONT;
			drawCellText(content, values[index], font, 7.6f, color, currentX, topY, COLUMN_WIDTHS[index]);
			currentX += COLUMN_WIDTHS[index];
		}
	}
	private Color getPdfColumnColor(int columnIndex, RecoveredIssue event) {
		/*
		 * Issue column.
		 */
		if(columnIndex == 3) {
			if("STALE_UPDATE".equalsIgnoreCase(event.getAlertType())) {
				return AMBER;
			}
			if("CONGESTED".equalsIgnoreCase(event.getAlertType()) || "PAGE_DOWN".equalsIgnoreCase(event.getAlertType()) || "UNKNOWN_STATE".equalsIgnoreCase(event.getAlertType())) {
				return RED;
			}
		}
		/*
		 * Recovered timestamp and final state.
		 */
		if(columnIndex == 6 || columnIndex == 8) {
			return GREEN;
		}
		return TEXT;
	}
	private void drawFilterValue(PDPageContentStream content, String label, String value, float x, float y)
	throws IOException {
		drawText(content, label + ":", BOLD_FONT, 7.5f, MUTED, x, y);
		drawText(content, value, REGULAR_FONT, 8.0f, TEXT, x + 40.0f, y);
	}
	private void drawCellText(PDPageContentStream content, String text, PDFont font, float fontSize, Color color, float cellX, float topY, float cellWidth)
	throws IOException {
		float padding = 4.0f;
		String fittedText = fitText(safePdfText(text), font, fontSize, cellWidth - padding - padding);
		drawText(content, fittedText, font, fontSize, color, cellX + padding, topY - 14.0f);
	}
	private void drawText(PDPageContentStream content, String text, PDFont font, float fontSize, Color color, float x, float y)
	throws IOException {
		content.beginText();
		content.setFont(font, fontSize);
		content.setNonStrokingColor(color);
		content.newLineAtOffset(x, y);
		content.showText(safePdfText(text));
		content.endText();
	}
	private void drawRightAlignedText(PDPageContentStream content, String text, PDFont font, float fontSize, Color color, float rightX, float y)
	throws IOException {
		String cleanText = safePdfText(text);
		float textWidth = font.getStringWidth(cleanText) / 1000.0f * fontSize;
		drawText(content, cleanText, font, fontSize, color, rightX - textWidth, y);
	}
	private String fitText(String value, PDFont font, float fontSize, float maximumWidth)
	throws IOException {
		if(value == null) {
			return "";
		}
		if(getTextWidth(value, font, fontSize) <= maximumWidth) {
			return value;
		}
		String suffix = "...";
		String working = value;
		while(working.length() > 0 && getTextWidth(working + suffix, font, fontSize) > maximumWidth) {
			working = working.substring(0, working.length() - 1);
		}
		return working + suffix;
	}
	private float getTextWidth(String text, PDFont font, float fontSize)
	throws IOException {
		return font.getStringWidth(safePdfText(text)) / 1000.0f * fontSize;
	}
	private float getTotalTableWidth() {
		float total = 0.0f;
		for(float width: COLUMN_WIDTHS) {
			total += width;
		}
		return total;
	}
	/* =====================================================
	   FORMATTING HELPERS
	   ===================================================== */
	private String csv(Object value) {
		if(value == null) {
			return "\"\"";
		}
		String text = String.valueOf(value);
		text = text.replace("\"", "\"\"");
		return "\"" + text + "\"";
	}
	private String formatChannel(String channel) {
		if(channel == null || channel.trim().isEmpty() || "N/A".equalsIgnoreCase(channel.trim())) {
			return "N/A";
		}
		String cleanChannel = channel.trim();
		if(cleanChannel.toUpperCase().startsWith("CH-")) {
			return cleanChannel;
		}
		return "CH-" + cleanChannel;
	}
	private String displayChannelFilter(String channel) {
		if(channel == null || channel.trim().isEmpty()) {
			return "All Channels";
		}
		return formatChannel(channel);
	}
	private String formatIssueName(String issue) {
		if(issue == null || issue.trim().isEmpty()) {
			return "";
		}
		return issue.trim().replace('_', ' ');
	}
	private String formatPdfTimestamp(String value) {
		if(value == null || value.trim().isEmpty()) {
			return "N/A";
		}
		/*
		 * Backend currently returns:
		 *
		 * yyyy-MM-dd HH:mm:ss
		 *
		 * Keep the value compact and predictable
		 * for the PDF table.
		 */
		return value.trim();
	}
	private String formatDuration(long totalSeconds) {
		if(totalSeconds < 0L) {
			totalSeconds = 0L;
		}
		if(totalSeconds < 60L) {
			return totalSeconds + "s";
		}
		long totalMinutes = totalSeconds / 60L;
		if(totalMinutes < 60L) {
			return totalMinutes + "m";
		}
		long hours = totalMinutes / 60L;
		long minutes = totalMinutes % 60L;
		if(hours < 24L) {
			if(minutes > 0L) {
				return hours + "h " + minutes + "m";
			}
			return hours + "h";
		}
		long days = hours / 24L;
		long remainingHours = hours % 24L;
		if(remainingHours > 0L) {
			return days + "d " + remainingHours + "h";
		}
		return days + "d";
	}
	/**
	 * Helvetica uses the WinAnsi encoding.
	 * Replace any unsupported Unicode characters
	 * with a safe question mark.
	 */
	private String safePdfText(Object value) {
		if(value == null) {
			return "";
		}
		String text = String.valueOf(value);
		StringBuilder result = new StringBuilder();
		for(int index = 0; index < text.length(); index++) {
			char character = text.charAt(index);
			if(character >= 32 && character <= 255) {
				result.append(character);
			} else {
				result.append('?');
			}
		}
		return result.toString();
	}
	private String displayFilter(String value, String defaultValue) {
		if(value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		return value.trim();
	}
	private String createFileTimestamp() {
		SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMdd-HHmmss");
		return formatter.format(new Date());
	}
	private String createDisplayTimestamp() {
		SimpleDateFormat formatter = new SimpleDateFormat("dd-MMM-yyyy HH:mm:ss");
		return formatter.format(new Date());
	}
	private String cleanParameter(String value) {
		if(value == null) {
			return null;
		}
		String cleanValue = value.trim();
		if(cleanValue.isEmpty() || "ALL".equalsIgnoreCase(cleanValue)) {
			return null;
		}
		return cleanValue;
	}
	private void setNoCacheHeaders(HttpServletResponse response) {
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
	}
	private void writeJsonError(HttpServletResponse response, String message)
	throws IOException {
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		ErrorResponse error = new ErrorResponse();
		error.setError(message == null ? "Unknown export error" : message);
		mapper.writeValue(response.getWriter(), error);
	}
	/* =====================================================
	   SUPPORT MODELS
	   ===================================================== */
	private static class PdfPageContext {
		private final PDPageContentStream content;
		private float currentY;
		PdfPageContext(PDPageContentStream content, float currentY) {
			this.content = content;
			this.currentY = currentY;
		}
		PDPageContentStream getContent() {
			return content;
		}
		float getCurrentY() {
			return currentY;
		}
		void setCurrentY(float currentY) {
			this.currentY = currentY;
		}
		void close()
		throws IOException {
			content.close();
		}
	}
	public static class ErrorResponse {
		private String error;
		public ErrorResponse() {}
		public String getError() {
			return error;
		}
		public void setError(String error) {
			this.error = error;
		}
	}
}