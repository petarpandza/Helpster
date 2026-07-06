package hr.fer.helpster.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.ArticleResponse;
import hr.fer.helpster.models.AuthUser;
import hr.fer.helpster.models.FieldValueResponse;
import hr.fer.helpster.models.PrintTicketRequest;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.TicketRepository;
import hr.fer.helpster.repository.UserRepository;
import hr.fer.helpster.repository.WorklogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TicketPdfService extends AbstractService {

    public record TicketPdfExport(byte[] content, String filename) {}

    private record PdfRenderContext(
            boolean canAnswer,
            boolean canAddWorklog,
            Map<Long, String> emailsByUserId,
            Integer totalWorklogMinutes
    ) {}

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final ArticleService articleService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final WorklogRepository worklogRepository;

    public TicketPdfExport printTicket(PrintTicketRequest request) {
        AuthUser currentUser = getAuthUser();

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(request.getTicketId());
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        long projectId = ticket.getProjectId();
        boolean canPrintTicket = userService.hasFunctionOnProject(
                currentUser.getId(),
                HelpsterConstants.FUNCTION_PRINT_TICKET,
                projectId
        );
        if (!canPrintTicket) {
            throw new AccessDeniedException("You do not have permission to print tickets on this project.");
        }

        populateFieldValues(ticket);

        // Reuses the overview visibility rules: drafts only for their creator,
        // worklog and agent-only article types hidden from users without the functions.
        List<ArticleResponse> articles = articleService.getArticlesForTicket(ticket.getId());

        PdfRenderContext context = buildRenderContext(currentUser, ticket, articles);
        ProjectResponse project = projectRepository.getProjectById(projectId);
        String html = buildTicketHtml(
                ticket,
                articles,
                currentUser,
                context,
                formatProjectName(project),
                OffsetDateTime.now()
        );

        byte[] pdf = renderPdf(html);
        String projectPart = ticket.getProjectShortName() != null ? ticket.getProjectShortName() : "project";
        return new TicketPdfExport(pdf, "ticket-%s-%d.pdf".formatted(projectPart, ticket.getId()));
    }

    private PdfRenderContext buildRenderContext(
            AuthUser currentUser,
            TicketResponse ticket,
            List<ArticleResponse> articles
    ) {
        long userId = currentUser.getId();
        long projectId = ticket.getProjectId();
        boolean canAnswer = userService.hasFunctionOnProject(
                userId,
                HelpsterConstants.FUNCTION_ANSWER_TICKET,
                projectId
        );
        boolean canAddWorklog = userService.hasFunctionOnProject(
                userId,
                HelpsterConstants.FUNCTION_ADD_WORKLOG,
                projectId
        );

        Set<Long> userIds = new HashSet<>();
        userIds.add(userId);
        if (ticket.getClientId() != null) {
            userIds.add(ticket.getClientId());
        }
        if (canAnswer && ticket.getAgentId() != null) {
            userIds.add(ticket.getAgentId());
        }
        for (ArticleResponse article : articles) {
            if (article.getCreatorId() != null) {
                userIds.add(article.getCreatorId());
            }
        }

        Map<Long, String> emailsByUserId = userRepository.getEmailsByUserIds(userIds);
        Integer totalWorklogMinutes = canAddWorklog
                ? worklogRepository.getTotalMinutesByTicket(ticket.getId())
                : null;

        return new PdfRenderContext(canAnswer, canAddWorklog, emailsByUserId, totalWorklogMinutes);
    }

    private void populateFieldValues(TicketResponse ticket) {
        Map<Long, List<FieldValueResponse>> fieldValuesByTicket =
                ticketRepository.getFieldValuesForTickets(List.of(ticket.getId()));
        List<FieldValueResponse> values = fieldValuesByTicket.get(ticket.getId());
        ticket.setFieldValues(values != null ? values : List.of());
    }

    private byte[] renderPdf(String html) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFont(() -> fontStream("/fonts/DejaVuSans.ttf"), "DejaVu Sans", 400, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> fontStream("/fonts/DejaVuSans-Bold.ttf"), "DejaVu Sans", 700, PdfRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(html, null);
            builder.toStream(output);
            builder.run();
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate ticket PDF.", e);
        }
    }

    private InputStream fontStream(String resourcePath) {
        return Objects.requireNonNull(
                TicketPdfService.class.getResourceAsStream(resourcePath),
                "Missing font resource: " + resourcePath
        );
    }

    private String buildTicketHtml(
            TicketResponse ticket,
            List<ArticleResponse> articles,
            AuthUser currentUser,
            PdfRenderContext context,
            String projectName,
            OffsetDateTime generatedAt
    ) {
        StringBuilder html = new StringBuilder();
        html.append("""
                <!DOCTYPE html>
                <html>
                <head>
                <meta charset="UTF-8"/>
                <style>
                """);
        html.append(TICKET_PDF_CSS);
        html.append("""
                </style>
                </head>
                <body>
                """);

        appendHeader(html, ticket, currentUser, context, generatedAt);
        appendSummary(html, ticket, context, projectName);
        appendFieldValues(html, ticket.getFieldValues());
        appendArticles(html, articles, context);

        html.append("</body></html>");
        return html.toString();
    }

    private void appendHeader(
            StringBuilder html,
            TicketResponse ticket,
            AuthUser currentUser,
            PdfRenderContext context,
            OffsetDateTime generatedAt
    ) {
        html.append("<div class=\"header\">");
        html.append("<div class=\"header-brand\">Helpster &#8212; Ticket export</div>");
        html.append("<h1>#").append(ticket.getId()).append(" ")
                .append(escape(defaultText(ticket.getTitle(), "Untitled ticket"))).append("</h1>");
        html.append("<div class=\"header-meta\">Generated ")
                .append(escape(formatDateTime(generatedAt)))
                .append(" by ")
                .append(formatUserWithEmail(currentUser.getId(), resolveGeneratedBy(currentUser), context.emailsByUserId()))
                .append("</div>");
        html.append("</div>");
    }

    private String resolveGeneratedBy(AuthUser currentUser) {
        String username = getAuthUsername();
        if (username != null && !username.isBlank()) {
            return username;
        }
        return Objects.toString(currentUser.getName(), "unknown");
    }

    private void appendSummary(StringBuilder html, TicketResponse ticket, PdfRenderContext context, String projectName) {
        html.append("<div class=\"section\"><h2>Summary</h2><table class=\"summary\">");
        appendSummaryRow(html, "Project", projectName);
        appendSummaryRow(html, "Status", ticket.getStatus());
        appendSummaryRowHtml(
                html,
                "Author",
                formatUserWithEmail(ticket.getClientId(), ticket.getClientUsername(), context.emailsByUserId())
        );
        if (context.canAnswer()) {
            appendSummaryRowHtml(
                    html,
                    "Assigned agent",
                    formatUserWithEmail(ticket.getAgentId(), ticket.getAgentUsername(), context.emailsByUserId())
            );
        }
        appendSummaryRow(html, "Created", formatDateTime(ticket.getCreatedAt()));
        if (context.totalWorklogMinutes() != null) {
            appendSummaryRow(html, "Total worklog", context.totalWorklogMinutes() + " min");
        }
        html.append("</table></div>");
    }

    private void appendSummaryRow(StringBuilder html, String label, String value) {
        html.append("<tr><td class=\"summary-label\">").append(escape(label))
                .append("</td><td>").append(escape(defaultText(value, "—")))
                .append("</td></tr>");
    }

    private void appendSummaryRowHtml(StringBuilder html, String label, String valueHtml) {
        html.append("<tr><td class=\"summary-label\">").append(escape(label))
                .append("</td><td>").append(valueHtml).append("</td></tr>");
    }

    private void appendFieldValues(StringBuilder html, List<FieldValueResponse> fieldValues) {
        html.append("<div class=\"section\"><h2>Ticket information</h2>");
        if (fieldValues == null || fieldValues.isEmpty()) {
            html.append("<p class=\"muted\">No field values.</p></div>");
            return;
        }
        html.append("<table class=\"summary\">");
        for (FieldValueResponse value : fieldValues) {
            appendSummaryRow(html, defaultText(value.getFieldName(), "Field"), value.getName());
        }
        html.append("</table></div>");
    }

    private void appendArticles(StringBuilder html, List<ArticleResponse> articles, PdfRenderContext context) {
        html.append("<div class=\"section\"><h2>Articles</h2>");
        if (articles == null || articles.isEmpty()) {
            html.append("<p class=\"muted\">No articles for this ticket.</p></div>");
            return;
        }
        for (ArticleResponse article : articles) {
            html.append("<div class=\"article\">");
            html.append("<div class=\"article-header\">");
            html.append("<span class=\"article-title\">")
                    .append(escape(defaultText(article.getTitle(), "Untitled article"))).append("</span>");
            html.append("<span class=\"article-type\">")
                    .append(escape(defaultText(article.getArticleTypeName(), "General"))).append("</span>");
            html.append("</div>");
            html.append("<div class=\"article-description\">")
                    .append(escapeMultiline(defaultText(article.getDescription(), "No description.")))
                    .append("</div>");
            html.append("<div class=\"article-meta\">")
                    .append(formatUserWithEmail(article.getCreatorId(), article.getCreatorUsername(), context.emailsByUserId()))
                    .append(" &#183; ")
                    .append(escape(formatDateTime(article.getCreatedAt())))
                    .append("</div>");
            html.append("</div>");
        }
        html.append("</div>");
    }

    private String formatProjectName(ProjectResponse project) {
        String longName = project.getLongName();
        String shortName = project.getShortName();
        if (longName != null && !longName.isBlank() && shortName != null && !shortName.isBlank()) {
            return longName + " (" + shortName + ")";
        }
        return defaultText(longName, defaultText(shortName, "—"));
    }

    private String formatUserWithEmail(Long userId, String username, Map<Long, String> emailsByUserId) {
        if (userId == null && (username == null || username.isBlank())) {
            return escape("—");
        }
        String displayName = escape(defaultText(username, "Unknown user"));
        String email = emailsByUserId.get(userId);
        if (email == null || email.isBlank()) {
            return displayName;
        }
        return displayName + " (<a href=\"mailto:" + escapeAttr(email) + "\">" + escape(email) + "</a>)";
    }

    private String formatDateTime(OffsetDateTime value) {
        return value != null ? DATE_TIME_FORMAT.format(value) : null;
    }

    private String defaultText(String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String escapeAttr(String value) {
        return escape(value).replace(" ", "%20");
    }

    private String escapeMultiline(String value) {
        return escape(value).replace("\r\n", "\n").replace("\n", "<br/>");
    }

    private static final String TICKET_PDF_CSS = """
            @page {
                size: A4;
                margin: 18mm 16mm;
                @bottom-center {
                    content: "Page " counter(page) " of " counter(pages);
                    font-family: 'DejaVu Sans', sans-serif;
                    font-size: 8pt;
                    color: #888888;
                }
            }
            body {
                font-family: 'DejaVu Sans', sans-serif;
                font-size: 10pt;
                color: #1f2933;
                line-height: 1.45;
            }
            a {
                color: #2f5f8f;
                text-decoration: none;
            }
            .header {
                border-bottom: 2pt solid #2f5f8f;
                padding-bottom: 8pt;
                margin-bottom: 14pt;
            }
            .header-brand {
                font-size: 9pt;
                color: #2f5f8f;
                text-transform: uppercase;
                letter-spacing: 1pt;
            }
            h1 {
                font-size: 16pt;
                margin: 4pt 0;
            }
            .header-meta {
                font-size: 9pt;
                color: #666666;
            }
            .section {
                margin-bottom: 14pt;
            }
            h2 {
                font-size: 12pt;
                color: #2f5f8f;
                border-bottom: 0.5pt solid #d0d7de;
                padding-bottom: 3pt;
                margin: 0 0 6pt 0;
            }
            table.summary {
                width: 100%;
                border-collapse: collapse;
            }
            table.summary td {
                padding: 3pt 6pt;
                border-bottom: 0.5pt solid #eceff1;
                vertical-align: top;
            }
            td.summary-label {
                width: 32%;
                color: #666666;
            }
            .article {
                border: 0.5pt solid #d0d7de;
                border-radius: 3pt;
                padding: 7pt 9pt;
                margin-bottom: 8pt;
                page-break-inside: avoid;
            }
            .article-header {
                margin-bottom: 4pt;
            }
            .article-title {
                font-weight: 700;
            }
            .article-type {
                float: right;
                font-size: 8pt;
                color: #2f5f8f;
                border: 0.5pt solid #2f5f8f;
                border-radius: 3pt;
                padding: 1pt 5pt;
            }
            .article-description {
                margin-bottom: 5pt;
            }
            .article-meta {
                font-size: 8.5pt;
                color: #888888;
            }
            .muted {
                color: #888888;
            }
            """;
}
