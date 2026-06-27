package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.ProjectFieldResponse;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.models.ReportRequest;
import hr.fer.helpster.models.TicketStatusCount;
import hr.fer.helpster.models.report.TicketRegisterEntry;
import hr.fer.helpster.models.report.TicketRegisterReport;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.ReportsRepository;
import hr.fer.helpster.repository.StatisticsRepository;
import hr.fer.helpster.repository.TicketRegisterFieldValueRow;
import hr.fer.helpster.validator.ReportsValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class ReportsService extends AbstractService {

    private static final String EXCEL_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportsRepository reportsRepository;
    private final StatisticsRepository statisticsRepository;
    private final ProjectRepository projectRepository;
    private final UserService userService;

    public ReportExport exportTicketRegister(ReportRequest request) {
        TicketRegisterReport report = buildTicketRegisterReport(request);
        byte[] content = buildTicketRegisterWorkbook(report);

        String filename = "ticket-register-%s-%s-%s.xlsx".formatted(
                sanitizeFilename(report.getProjectShortName()),
                formatReportDate(report.getStartDate()),
                formatReportDate(report.getEndDate())
        );

        return new ReportExport(filename, EXCEL_CONTENT_TYPE, content);
    }

    private TicketRegisterReport buildTicketRegisterReport(ReportRequest request) {
        ReportsValidator.validateTicketRegisterRequest(request);
        ensureCanCreateTicketRegisterReport(request.getProjectId());

        long projectId = request.getProjectId();
        ProjectResponse project = projectRepository.getProjectById(projectId);
        List<String> fieldColumns = getFieldColumns(projectId);
        List<TicketRegisterEntry> tickets = reportsRepository.getTicketRegister(
                projectId,
                request.getStartDate(),
                request.getEndDate()
        );
        attachFieldValues(tickets, reportsRepository.getTicketRegisterFieldValues(
                projectId,
                request.getStartDate(),
                request.getEndDate()
        ));
        List<TicketStatusCount> statuses = statisticsRepository.getTicketStatusDistribution(
                projectId,
                request.getStartDate(),
                request.getEndDate(),
                null
        );

        long totalWorklogMinutes = tickets.stream()
                .mapToLong(ticket -> ticket.getTotalWorklogMinutes() != null ? ticket.getTotalWorklogMinutes() : 0)
                .sum();

        OffsetDateTime generatedAt = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);

        TicketRegisterReport report = new TicketRegisterReport();
        report.setProjectId(project.getId());
        report.setProjectShortName(project.getShortName());
        report.setProjectLongName(project.getLongName());
        report.setScope("project");
        report.setStartDate(request.getStartDate());
        report.setEndDate(request.getEndDate());
        report.setGeneratedAt(generatedAt);
        report.setGeneratedByUsername(resolveGeneratedByUsername());
        report.setFieldColumns(fieldColumns);
        report.setTotalTickets((long) tickets.size());
        report.setTotalWorklogMinutes(totalWorklogMinutes);
        report.setStatuses(statuses);
        report.setTickets(tickets);
        return report;
    }

    private List<String> getFieldColumns(long projectId) {
        return projectRepository.getProjectFields(projectId).stream()
                .map(ProjectFieldResponse::getName)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.toList());
    }

    private void attachFieldValues(List<TicketRegisterEntry> tickets, List<TicketRegisterFieldValueRow> fieldValues) {
        Map<Long, Map<String, String>> valuesByTicket = new HashMap<>();
        for (TicketRegisterFieldValueRow row : fieldValues) {
            valuesByTicket
                    .computeIfAbsent(row.ticketId(), _id -> new LinkedHashMap<>())
                    .put(row.fieldName(), row.fieldValueName());
        }

        for (TicketRegisterEntry ticket : tickets) {
            Map<String, String> ticketFieldValues = valuesByTicket.getOrDefault(
                    ticket.getTicketId(),
                    Map.of()
            );
            ticket.setFieldValuesByName(new LinkedHashMap<>(ticketFieldValues));
        }
    }

    private String resolveGeneratedByUsername() {
        String username = getAuthUsername();
        if (username != null && !username.isBlank()) {
            return username;
        }
        return Objects.toString(getAuthUser().getName(), "");
    }

    private void ensureCanCreateTicketRegisterReport(long projectId) {
        long currentUserId = getAuthUser().getId();
        boolean hasFunction = userService.hasFunctionOnProject(
                currentUserId,
                HelpsterConstants.FUNCTION_TICKET_REGISTER_REPORT,
                projectId
        );
        if (!hasFunction) {
            throw new AccessDeniedException("You do not have permission to create ticket register reports on this project.");
        }
    }

    private byte[] buildTicketRegisterWorkbook(TicketRegisterReport report) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {

            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml());
            writeZipEntry(zip, "_rels/.rels", rootRelationshipsXml());
            writeZipEntry(zip, "xl/workbook.xml", workbookXml());
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelationshipsXml());
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", ticketRegisterSheetXml(report));

            zip.finish();
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate ticket register workbook.", e);
        }
    }

    private String ticketRegisterSheetXml(TicketRegisterReport report) {
        StringBuilder sheetData = new StringBuilder();
        int row = 1;
        List<String> fieldColumns = report.getFieldColumns() != null ? report.getFieldColumns() : List.of();

        appendRow(sheetData, row++, "Ticket Register");
        appendRow(sheetData, row++, "Project", "%s - %s".formatted(
                value(report.getProjectShortName()),
                value(report.getProjectLongName())
        ));
        appendRow(sheetData, row++, "Generated by", value(report.getGeneratedByUsername()));
        appendRow(sheetData, row++, "Start date", formatReportDate(report.getStartDate()));
        appendRow(sheetData, row++, "End date", formatReportDate(report.getEndDate()));
        appendRow(sheetData, row++, "Generated at", formatGeneratedAt(report.getGeneratedAt()));
        appendRow(sheetData, row++, "Total tickets", value(report.getTotalTickets()));
        appendRow(sheetData, row++, "Total worklog minutes", value(report.getTotalWorklogMinutes()));
        appendRow(sheetData, row++);

        appendRow(sheetData, row++, "Status Summary");
        appendRow(sheetData, row++, "Status", "Tickets");
        for (TicketStatusCount status : report.getStatuses()) {
            appendRow(
                    sheetData,
                    row++,
                    value(status.getStatusName()),
                    value(status.getTicketCount())
            );
        }
        appendRow(sheetData, row++);

        appendRow(sheetData, row++, "Tickets");
        List<String> ticketHeader = new ArrayList<>(List.of(
                "Ticket ID",
                "Title",
                "Created",
                "Author",
                "Agent",
                "Status"
        ));
        ticketHeader.addAll(fieldColumns);
        ticketHeader.add("Worklog minutes");
        ticketHeader.add("Last updated");
        appendRow(sheetData, row++, ticketHeader.toArray(String[]::new));

        for (TicketRegisterEntry ticket : report.getTickets()) {
            List<String> ticketRow = new ArrayList<>(List.of(
                    value(ticket.getTicketId()),
                    value(ticket.getTitle()),
                    value(ticket.getCreatedAt()),
                    value(ticket.getAuthorUsername()),
                    value(ticket.getAgentUsername()),
                    value(ticket.getStatusName())
            ));

            Map<String, String> fieldValuesByName = ticket.getFieldValuesByName() != null
                    ? ticket.getFieldValuesByName()
                    : Map.of();
            for (String fieldName : fieldColumns) {
                ticketRow.add(value(fieldValuesByName.get(fieldName)));
            }

            ticketRow.add(value(ticket.getTotalWorklogMinutes()));
            ticketRow.add(value(ticket.getModifiedAt()));
            appendRow(sheetData, row++, ticketRow.toArray(String[]::new));
        }

        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                %s
                  </sheetData>
                </worksheet>
                """.formatted(sheetData);
    }

    private void appendRow(StringBuilder xml, int rowNumber, String... values) {
        xml.append("    <row r=\"").append(rowNumber).append("\">");
        for (int i = 0; i < values.length; i++) {
            xml.append("<c r=\"")
                    .append(columnName(i + 1))
                    .append(rowNumber)
                    .append("\" t=\"inlineStr\"><is><t>")
                    .append(escapeXml(values[i]))
                    .append("</t></is></c>");
        }
        xml.append("</row>\n");
    }

    private String formatReportDate(OffsetDateTime value) {
        return value == null ? "" : value.toLocalDate().toString();
    }

    private String formatGeneratedAt(OffsetDateTime value) {
        if (value == null) {
            return "";
        }
        return value.withNano(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    private String contentTypesXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>
                """;
    }

    private String rootRelationshipsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>
                """;
    }

    private String workbookXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="Ticket Register" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>
                """;
    }

    private String workbookRelationshipsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>
                """;
    }

    private void writeZipEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private String columnName(int index) {
        StringBuilder name = new StringBuilder();
        int current = index;
        while (current > 0) {
            current--;
            name.insert(0, (char) ('A' + (current % 26)));
            current /= 26;
        }
        return name.toString();
    }

    private String escapeXml(String value) {
        return value(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private String sanitizeFilename(String value) {
        String sanitized = value(value)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9-]+", "-")
                .replaceAll("(^-+|-+$)", "");
        return sanitized.isBlank() ? "project" : sanitized;
    }

    private String value(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    public record ReportExport(String filename, String contentType, byte[] content) {
    }
}
