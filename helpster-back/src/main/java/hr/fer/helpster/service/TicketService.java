package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.*;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.EmailTemplateRepository;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.TicketRepository;
import hr.fer.helpster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Log4j2
@Service
@RequiredArgsConstructor
public class TicketService extends AbstractService {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final ProjectRepository projectRepository;
    private final ArticleRepository articleRepository;
    private final EmailService emailService;
    private final EmailTemplateRepository emailTemplateRepository;

    @Value("${helpster.frontend.base-url}")
    private String frontendBaseUrl;

    @Transactional
    public void createTicket(CreateTicketRequest request) {
        long authorId = getAuthUser().getId();
        ensureCurrentUserAllocatedToProject(authorId, request.getProjectId());

        boolean canCreateTicket = userService.hasFunctionOnProject(
                authorId,
                HelpsterConstants.FUNCTION_CREATE_TICKET,
                request.getProjectId()
        );
        if (!canCreateTicket) {
            throw new IllegalArgumentException("You do not have permission to create tickets on this project.");
        }

        List<ProjectFieldResponse> projectFields = projectRepository.getProjectFields(request.getProjectId());
        if (projectFields.isEmpty()) {
            throw new IllegalArgumentException("Project has no fields configured.");
        }

        validateFieldValueIdsForProject(request.getProjectId(), request.getFieldValueIds());

        long initialStatusId = 1L;
        long ticketId = ticketRepository.insertTicket(request, authorId, initialStatusId);
        ticketRepository.insertTicketFieldValues(ticketId, request.getFieldValueIds());

        ArticleRequest articleRequest = new ArticleRequest()
                .title(request.getTitle())
                .description(request.getDescription())
                .ticketId(ticketId)
                .articleTypeId(HelpsterConstants.ARTICLE_NEW_TICKET);
        articleRepository.insertArticle(articleRequest, authorId);

        sendNewTicketEmails(ticketId, request.getTitle(), request.getProjectId(), authorId);
    }

    private void sendNewTicketEmails(long ticketId, String ticketTitle, long projectId, long authorId) {
        try {
            UserResponse author = userRepository.getUserById(authorId);
            ProjectResponse project = projectRepository.getProjectById(projectId);
            String ticketUrl = frontendBaseUrl + "/tickets/overview?ticketId=" + ticketId;

            Map<String, String> placeholders = Map.of(
                    "{{ticketId}}", String.valueOf(ticketId),
                    "{{ticketTitle}}", ticketTitle,
                    "{{authorName}}", author.getFirstName() + " " + author.getLastName(),
                    "{{projectName}}", project.getLongName(),
                    "{{ticketUrl}}", ticketUrl
            );

            Map<String, String> authorTemplate = emailTemplateRepository.getTemplateById(HelpsterConstants.EMAIL_TEMPLATE_NEW_TICKET);
            String authorSubject = replacePlaceholders(authorTemplate.get("subject"), placeholders);
            String authorBody = replacePlaceholders(authorTemplate.get("body"), placeholders);
            emailService.sendEmail(author.getEmail(), authorSubject, authorBody);

            Map<String, String> agentTemplate = emailTemplateRepository.getTemplateById(HelpsterConstants.EMAIL_TEMPLATE_NEW_TICKET_AGENT);
            List<UserResponse> agents = userRepository.getAgentsForProject(projectId);
            List<String> agentEmails = agents.stream().map(UserResponse::getEmail).toList();
            String agentSubject = replacePlaceholders(agentTemplate.get("subject"), placeholders);
            String agentBody = replacePlaceholders(agentTemplate.get("body"), placeholders);

            emailService.sendEmail(agentEmails, agentSubject, agentBody);
        } catch (Exception e) {
            log.error("Failed to send new-ticket emails for ticket {}: {}", ticketId, e.getMessage(), e);
        }
    }

    private String replacePlaceholders(String template, Map<String, String> placeholders) {
        String result = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }

    public GetTicketsResponse getTickets(GetTicketsRequest request) {
        long userId = getAuthUser().getId();
        ensureCurrentUserAllocatedToProject(userId, request.getProjectId());

        int offset = request.getOffset() != null ? request.getOffset() : 0;
        int limit = request.getLimit() != null ? request.getLimit() : 25;

        TicketFilter filter = request.getFilter();
        List<Long> statusIds = null;
        String search = null;
        OffsetDateTime createdAtStart = null;
        OffsetDateTime createdAtEnd = null;
        List<Long> clientIds = null;
        List<Long> agentIds = null;
        if (filter != null) {
            if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
                search = filter.getSearch().trim();
            }
            if (filter.getStatusIds() != null && !filter.getStatusIds().isEmpty()) {
                statusIds = filter.getStatusIds();
            }
            createdAtStart = filter.getCreatedAtStart();
            createdAtEnd = filter.getCreatedAtEnd();
            if (filter.getClientIds() != null && !filter.getClientIds().isEmpty()) {
                clientIds = filter.getClientIds();
            }
            if (filter.getAgentIds() != null && !filter.getAgentIds().isEmpty()) {
                agentIds = filter.getAgentIds();
            }
        }

        TicketPageResult page = ticketRepository.getTickets(
                request.getProjectId(),
                offset,
                limit,
                request.getSort(),
                search,
                statusIds,
                createdAtStart,
                createdAtEnd,
                clientIds,
                agentIds
        );

        List<TicketResponse> tickets = page.tickets();
        populateFieldValues(tickets);

        return new GetTicketsResponse()
                .tickets(tickets)
                .totalCount(page.totalCount());
    }

    public TicketResponse getTicket(Long ticketId) {
        long userId = getAuthUser().getId();
        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(ticketId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        ensureCurrentUserAllocatedToProject(userId, ticket.getProjectId());
        return withFieldValues(ticket);
    }

    @Transactional
    public TicketResponse assignAgent(AssignAgentRequest request) {
        long currentUserId = getAuthUser().getId();

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(request.getTicketId());
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        long projectId = ticket.getProjectId();

        boolean hasAssignFunction = userService.hasFunctionOnProject(
                currentUserId,
                HelpsterConstants.FUNCTION_ASSIGN_AGENT,
                projectId
        );
        if (!hasAssignFunction) {
            throw new IllegalArgumentException("You do not have permission to assign agents on this project.");
        }

        List<UserResponse> agents = userRepository.getAgentsForProject(projectId);
        boolean isValidAgent = agents.stream().anyMatch(a -> request.getAgentId().equals(a.getId()));
        if (!isValidAgent) {
            throw new IllegalArgumentException("Selected user is not a valid agent for this project.");
        }

        String previousAgentUsername = ticket.getAgentUsername();

        ticketRepository.updateTicketAgent(request.getTicketId(), request.getAgentId(), currentUserId);

        if (ticket.getStatusId() == HelpsterConstants.STATUS_NEW_TICKET) {
            ticketRepository.updateTicketStatus(request.getTicketId(), HelpsterConstants.STATUS_IN_ANALYSIS);
        }

        String newAgentUsername = userRepository.getUserById(request.getAgentId()).getUsername();
        String articleDescription = buildAgentChangeDescription(previousAgentUsername, newAgentUsername, request.getAssignMessage());

        ArticleRequest articleRequest = new ArticleRequest()
                .title("Agent Change")
                .description(articleDescription)
                .ticketId(request.getTicketId())
                .articleTypeId(HelpsterConstants.ARTICLE_AGENT_CHANGE);
        articleRepository.insertArticle(articleRequest, currentUserId);

        return withFieldValues(ticketRepository.getTicketById(request.getTicketId()));
    }

    @Transactional
    public TicketResponse sendToDevelopment(SendToDevelopmentRequest request) {
        long currentUserId = getAuthUser().getId();

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(request.getTicketId());
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        long projectId = ticket.getProjectId();
        boolean hasSendToDevelopmentFunction = userService.hasFunctionOnProject(
                currentUserId,
                HelpsterConstants.FUNCTION_SEND_TO_DEVELOPMENT,
                projectId
        );
        if (!hasSendToDevelopmentFunction) {
            throw new IllegalArgumentException("You do not have permission to send tickets to development on this project.");
        }

        if (ticket.getStatusId() == HelpsterConstants.STATUS_NEW_TICKET) {
            throw new IllegalArgumentException("New tickets cannot be sent to development.");
        }
        if (ticket.getStatusId() == HelpsterConstants.STATUS_CLOSED) {
            throw new IllegalArgumentException("Closed tickets cannot be sent to development.");
        }

        ticketRepository.updateTicketStatus(request.getTicketId(), HelpsterConstants.STATUS_IN_DEVELOPMENT);

        String articleDescription = "Ticket sent to development.";
        if (request.getDevelopmentMessage() != null && !request.getDevelopmentMessage().isBlank()) {
            articleDescription += "\n\n" + request.getDevelopmentMessage().trim();
        }

        ArticleRequest articleRequest = new ArticleRequest()
                .title("Development")
                .description(articleDescription)
                .ticketId(request.getTicketId())
                .articleTypeId(HelpsterConstants.ARTICLE_DEVELOPMENT);
        articleRepository.insertArticle(articleRequest, currentUserId);

        return withFieldValues(ticketRepository.getTicketById(request.getTicketId()));
    }

    private String buildAgentChangeDescription(String previousAgent, String newAgent, String assignMessage) {
        String text;
        if (previousAgent == null || previousAgent.isBlank()) {
            text = "Agent assigned: " + newAgent;
        } else {
            text = "Agent changed from " + previousAgent + " to " + newAgent;
        }

        if (assignMessage != null && !assignMessage.isBlank()) {
            text += "\n\n" + assignMessage.trim();
        }
        return text;
    }

    private void ensureCurrentUserAllocatedToProject(long userId, long projectId) {
        if (!projectRepository.isUserAllocatedToProject(userId, projectId)) {
            throw new IllegalArgumentException("User is not allocated to this project.");
        }
    }

    @Transactional
    public TicketResponse answerTicket(AnswerTicketRequest request) {
        long currentUserId = getAuthUser().getId();
        long articleId = request.getArticleId();

        ArticleResponse article;
        try {
            article = articleRepository.getArticleById(articleId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Article not found.");
        }

        if (article.getArticleTypeId() != HelpsterConstants.ARTICLE_ANSWER_DRAFT) {
            throw new IllegalArgumentException("Only answer drafts can be submitted with this action.");
        }

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(article.getTicketId());
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        long projectId = ticket.getProjectId();
        boolean canAnswer = userService.hasFunctionOnProject(
                currentUserId,
                HelpsterConstants.FUNCTION_ANSWER_TICKET,
                projectId
        );
        if (!canAnswer) {
            throw new AccessDeniedException("You do not have permission to answer tickets on this project.");
        }

        Long agentId = ticket.getAgentId();
        if (agentId == null || agentId != currentUserId) {
            throw new IllegalArgumentException("Only the assigned agent can submit this answer.");
        }

        long statusId = ticket.getStatusId();
        if (statusId == HelpsterConstants.STATUS_CLOSED || statusId == HelpsterConstants.STATUS_CANCELLED) {
            throw new IllegalArgumentException("This ticket cannot be answered in its current state.");
        }

        AnswerTicketRequest.AnswerTypeEnum answerType = request.getAnswerType();

        long newStatusId;
        switch (answerType) {
            case ANSWER -> {
                newStatusId = HelpsterConstants.STATUS_ANSWERED;
            }
            case REQUIRES_ADDITIONAL_INFORMATION -> {
                newStatusId = HelpsterConstants.STATUS_ADDITIONAL_INFO_REQUIRED;
            }
            case CANCELLED -> {
                newStatusId = HelpsterConstants.STATUS_CANCELLED;
            }
            default -> {
                throw new IllegalArgumentException("Unsupported answer type: " + answerType);
            }
        }

        ticketRepository.updateTicketStatus(ticket.getId(), newStatusId);

        ArticleRequest updateRequest = new ArticleRequest()
                .title(article.getTitle())
                .description(article.getDescription())
                .articleTypeId(HelpsterConstants.ARTICLE_ANSWER);
        int updated = articleRepository.updateArticle(articleId, updateRequest);
        if (updated == 0) {
            throw new IllegalStateException("Failed to update article.");
        }

        ticketRepository.updateTicketAnswerDate(ticket.getId());

        TicketResponse updatedTicket = ticketRepository.getTicketById(ticket.getId());

        sendAnswerEmail(updatedTicket);

        return withFieldValues(updatedTicket);
    }

    @Transactional
    public TicketResponse supplementTicket(SupplementTicketRequest request) {
        long currentUserId = getAuthUser().getId();
        long articleId = request.getArticleId();

        ArticleResponse article;
        try {
            article = articleRepository.getArticleById(articleId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Article not found.");
        }

        if (article.getArticleTypeId() != HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT) {
            throw new IllegalArgumentException("Only additional info drafts can be submitted with this action.");
        }

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(article.getTicketId());
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        long projectId = ticket.getProjectId();

        boolean canSupplement = userService.hasFunctionOnProject(
                currentUserId,
                HelpsterConstants.FUNCTION_SUPPLEMENT_TICKET,
                projectId
        );
        if (!canSupplement) {
            throw new AccessDeniedException("You do not have permission to supplement tickets on this project.");
        }

        Long clientId = ticket.getClientId();
        if (clientId == null || clientId != currentUserId) {
            throw new IllegalArgumentException("Only the ticket author can supplement this ticket.");
        }

        long statusId = ticket.getStatusId();
        if (statusId == HelpsterConstants.STATUS_CLOSED || statusId == HelpsterConstants.STATUS_CANCELLED) {
            throw new IllegalArgumentException("Closed tickets cannot be supplemented.");
        }

        if (statusId != HelpsterConstants.STATUS_NEW_TICKET) {
            ticketRepository.updateTicketStatus(ticket.getId(), HelpsterConstants.STATUS_IN_ANALYSIS);
        }

        ArticleRequest updateRequest = new ArticleRequest()
                .title(article.getTitle())
                .description(article.getDescription())
                .articleTypeId(HelpsterConstants.ARTICLE_ADDITIONAL_INFO);
        int updated = articleRepository.updateArticle(articleId, updateRequest);
        if (updated == 0) {
            throw new IllegalStateException("Failed to update article.");
        }

        TicketResponse updatedTicket = ticketRepository.getTicketById(ticket.getId());

        sendSupplementEmail(updatedTicket);

        return withFieldValues(updatedTicket);
    }

    @Transactional
    public ChangeFieldValuesResponse changeFieldValues(ChangeFieldValuesRequest request) {
        long currentUserId = getAuthUser().getId();

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(request.getTicketId());
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        long projectId = ticket.getProjectId();
        boolean canChangeFields = userService.hasFunctionOnProject(
                currentUserId,
                HelpsterConstants.FUNCTION_CHANGE_TICKET_FIELDS,
                projectId
        );
        if (!canChangeFields) {
            throw new IllegalArgumentException("You do not have permission to change ticket fields on this project.");
        }

        long statusId = ticket.getStatusId();
        if (statusId == HelpsterConstants.STATUS_CLOSED || statusId == HelpsterConstants.STATUS_CANCELLED) {
            throw new IllegalArgumentException("Cannot change field values on a closed or cancelled ticket.");
        }

        List<Long> newIds = request.getFieldValueIds();
        validateFieldValueIdsForProject(projectId, newIds);

        ticket = withFieldValues(ticket);
        List<FieldValueResponse> currentValues = ticket.getFieldValues() != null ? ticket.getFieldValues() : List.of();
        Set<Long> currentIdSet = currentValues.stream()
                .map(FieldValueResponse::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (currentIdSet.equals(new HashSet<>(newIds))) {
            throw new IllegalArgumentException("Field values are unchanged.");
        }

        String articleDescription = buildFieldChangeDescription(currentValues, projectId, newIds);

        ticketRepository.replaceTicketFieldValues(request.getTicketId(), newIds);

        ArticleRequest articleRequest = new ArticleRequest()
                .title("Information change")
                .description(articleDescription)
                .ticketId(request.getTicketId())
                .articleTypeId(HelpsterConstants.ARTICLE_INFORMATION_CHANGE);
        long articleId = articleRepository.insertArticle(articleRequest, currentUserId);
        ArticleResponse createdArticle = articleRepository.getArticleById(articleId);

        TicketResponse updatedTicket = withFieldValues(ticketRepository.getTicketById(request.getTicketId()));

        return new ChangeFieldValuesResponse()
                .ticketResponse(updatedTicket)
                .createdArticle(createdArticle);
    }

    private void validateFieldValueIdsForProject(long projectId, List<Long> ids) {
        List<ProjectFieldResponse> projectFields = projectRepository.getProjectFields(projectId);
        if (projectFields.isEmpty()) {
            throw new IllegalArgumentException("Project has no fields configured.");
        }
        if (ids.size() != projectFields.size()) {
            throw new IllegalArgumentException("fieldValueIds must include exactly one value per project field.");
        }

        List<Map<String, Object>> rows = ticketRepository.getFieldValueToFieldIdForProject(projectId, ids);
        if (rows.size() != ids.size()) {
            throw new IllegalArgumentException("Some fieldValueIds do not belong to the selected project.");
        }

        Set<Long> fieldIdsSelected = new HashSet<>();
        for (Map<String, Object> r : rows) {
            long fieldId = ((Number) r.get("field_id")).longValue();
            fieldIdsSelected.add(fieldId);
        }
        if (fieldIdsSelected.size() != ids.size()) {
            throw new IllegalArgumentException("fieldValueIds must not contain multiple values for the same field.");
        }

        Set<Long> requiredFieldIds = projectFields.stream()
                .map(ProjectFieldResponse::getId)
                .collect(Collectors.toSet());
        if (!requiredFieldIds.equals(fieldIdsSelected)) {
            throw new IllegalArgumentException("fieldValueIds must cover all fields for the selected project.");
        }
    }

    private String buildFieldChangeDescription(
            List<FieldValueResponse> currentValues,
            long projectId,
            List<Long> newIds
    ) {
        Map<Long, FieldValueResponse> currentByFieldId = currentValues.stream()
                .filter(v -> v.getFieldId() != null)
                .collect(Collectors.toMap(FieldValueResponse::getFieldId, v -> v, (a, _b) -> a));

        Map<Long, FieldValueResponse> newByFieldId = projectRepository.getFieldValues(projectId).stream()
                .filter(v -> v.getId() != null && newIds.contains(v.getId()))
                .filter(v -> v.getFieldId() != null)
                .collect(Collectors.toMap(FieldValueResponse::getFieldId, v -> v, (a, _b) -> a));

        Set<Long> fieldIds = new HashSet<>();
        fieldIds.addAll(currentByFieldId.keySet());
        fieldIds.addAll(newByFieldId.keySet());

        StringBuilder sb = new StringBuilder();
        for (Long fieldId : fieldIds.stream().sorted().toList()) {
            FieldValueResponse oldVal = currentByFieldId.get(fieldId);
            FieldValueResponse newVal = newByFieldId.get(fieldId);
            if (newVal == null) {
                continue;
            }
            if (oldVal != null && Objects.equals(oldVal.getId(), newVal.getId())) {
                continue;
            }
            String fieldName = newVal.getFieldName() != null ? newVal.getFieldName() : "Field";
            String oldName = oldVal != null && oldVal.getName() != null ? oldVal.getName() : "—";
            sb.append(fieldName).append(": ").append(oldName).append(" → ").append(newVal.getName()).append('\n');
        }

        String description = sb.toString().trim();
        return description.isEmpty() ? "Ticket field values updated." : description;
    }

    private void populateFieldValues(List<TicketResponse> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            return;
        }

        List<Long> ticketIds = tickets.stream()
                .map(TicketResponse::getId)
                .filter(Objects::nonNull)
                .toList();
        if (ticketIds.isEmpty()) {
            return;
        }

        Map<Long, List<FieldValueResponse>> fieldValuesByTicket =
                ticketRepository.getFieldValuesForTickets(ticketIds);
        for (TicketResponse ticket : tickets) {
            List<FieldValueResponse> values = fieldValuesByTicket.get(ticket.getId());
            ticket.setFieldValues(values != null ? values : List.of());
        }
    }

    private TicketResponse withFieldValues(TicketResponse ticket) {
        if (ticket == null) {
            return null;
        }
        populateFieldValues(List.of(ticket));
        return ticket;
    }

    private void sendSupplementEmail(TicketResponse ticket) {
        try {
            Long clientId = ticket.getClientId();
            if (clientId == null) {
                return;
            }

            UserResponse author = userRepository.getUserById(clientId);
            ProjectResponse project = projectRepository.getProjectById(ticket.getProjectId());
            String ticketUrl = frontendBaseUrl + "/tickets/overview?ticketId=" + ticket.getId();

            Map<String, String> placeholders = Map.of(
                    "{{ticketId}}", String.valueOf(ticket.getId()),
                    "{{ticketTitle}}", ticket.getTitle(),
                    "{{authorName}}", author.getFirstName() + " " + author.getLastName(),
                    "{{projectName}}", project.getLongName(),
                    "{{ticketUrl}}", ticketUrl
            );

            Long agentId = ticket.getAgentId();
            Map<String, String> template = emailTemplateRepository.getTemplateById(HelpsterConstants.EMAIL_TEMPLATE_SUPPLEMENT);

            if (agentId != null) {
                UserResponse agent = userRepository.getUserById(agentId);
                Map<String, String> agentPlaceholders = new java.util.HashMap<>(placeholders);
                agentPlaceholders.put("{{agentName}}", agent.getFirstName() + " " + agent.getLastName());

                String subject = replacePlaceholders(template.get("subject"), agentPlaceholders);
                String body = replacePlaceholders(template.get("body"), agentPlaceholders);
                emailService.sendEmail(agent.getEmail(), subject, body);
            } else {
                List<UserResponse> agents = userRepository.getAgentsForProject(ticket.getProjectId());
                List<String> agentEmails = agents.stream().map(UserResponse::getEmail).toList();

                Map<String, String> agentPlaceholders = new java.util.HashMap<>(placeholders);
                agentPlaceholders.put("{{agentName}}", "agent");

                String subject = replacePlaceholders(template.get("subject"), agentPlaceholders);
                String body = replacePlaceholders(template.get("body"), agentPlaceholders);
                emailService.sendEmail(agentEmails, subject, body);
            }
        } catch (Exception e) {
            log.error("Failed to send supplement email for ticket {}: {}", ticket.getId(), e.getMessage(), e);
        }
    }

    private void sendAnswerEmail(TicketResponse ticket) {
        try {
            Long clientId = ticket.getClientId();
            if (clientId == null) {
                return;
            }

            UserResponse author = userRepository.getUserById(clientId);
            ProjectResponse project = projectRepository.getProjectById(ticket.getProjectId());
            String ticketUrl = frontendBaseUrl + "/tickets/overview?ticketId=" + ticket.getId();

            Map<String, String> placeholders = Map.of(
                    "{{ticketId}}", String.valueOf(ticket.getId()),
                    "{{ticketTitle}}", ticket.getTitle(),
                    "{{authorName}}", author.getFirstName() + " " + author.getLastName(),
                    "{{projectName}}", project.getLongName(),
                    "{{ticketUrl}}", ticketUrl
            );

            Map<String, String> template = emailTemplateRepository.getTemplateById(HelpsterConstants.EMAIL_TEMPLATE_ANSWER);
            String subject = replacePlaceholders(template.get("subject"), placeholders);
            String body = replacePlaceholders(template.get("body"), placeholders);
            emailService.sendEmail(author.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("Failed to send answer email for ticket {}: {}", ticket.getId(), e.getMessage(), e);
        }
    }
}