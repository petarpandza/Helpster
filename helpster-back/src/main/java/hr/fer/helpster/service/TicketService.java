package hr.fer.helpster.service;

import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.CreateTicketResponse;
import hr.fer.helpster.models.GetTicketsRequest;
import hr.fer.helpster.models.ProjectFieldResponse;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.TicketRepository;
import hr.fer.helpster.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TicketService extends AbstractService {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    public TicketService(
            TicketRepository ticketRepository,
            UserRepository userRepository,
            ProjectRepository projectRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
    }

    @Transactional
    public CreateTicketResponse createTicket(CreateTicketRequest request) {
        validateRequest(request);

        long authorId = getCurrentUserIdFromDb();
        ensureCurrentUserAllocatedToProject(authorId, request.getProjectId());

        List<ProjectFieldResponse> projectFields = projectRepository.getProjectFields(request.getProjectId());
        if (projectFields.isEmpty()) {
            throw new IllegalArgumentException("Project has no fields configured.");
        }

        List<Long> ids = request.getFieldValueIds();
        if (ids.size() != projectFields.size()) {
            throw new IllegalArgumentException("fieldValueIds must include exactly one value per project field.");
        }

        List<Map<String, Object>> rows = ticketRepository.getFieldValueToFieldIdForProject(request.getProjectId(), ids);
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

        Set<Long> requiredFieldIds = projectFields.stream().map(ProjectFieldResponse::getId)
                .collect(java.util.stream.Collectors.toSet());
        if (!requiredFieldIds.equals(fieldIdsSelected)) {
            throw new IllegalArgumentException("fieldValueIds must cover all fields for the selected project.");
        }

        int initialStatus = 1;
        long ticketId = ticketRepository.insertTicket(request, authorId, initialStatus);
        ticketRepository.insertTicketFieldValues(ticketId, ids);

        return new CreateTicketResponse().id(String.valueOf(ticketId));
    }

    public List<TicketResponse> getTickets(GetTicketsRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request is required.");
        }
        if (request.getProjectId() < 0) {
            throw new IllegalArgumentException("Invalid projectId.");
        }

        long userId = getCurrentUserIdFromDb();

        if (request.getProjectId() == 0) {
            List<ProjectResponse> projects = projectRepository.getProjectsForUser(userId);
            List<Long> projectIds = projects.stream().map(ProjectResponse::getId).toList();
            if (projectIds.isEmpty()) {
                return List.of();
            }
            return ticketRepository.getTicketsForProjects(projectIds);
        }

        ensureCurrentUserAllocatedToProject(userId, request.getProjectId());
        return ticketRepository.getTicketsForProjects(List.of(request.getProjectId()));
    }

    private void validateRequest(CreateTicketRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required.");
        if (r.getProjectId() <= 0)
            throw new IllegalArgumentException("projectId is required.");
        if (r.getTitle() == null || r.getTitle().isBlank() || r.getTitle().trim().length() > 200) {
            throw new IllegalArgumentException("title is required (max 200).");
        }
        if (r.getDescription() == null || r.getDescription().isBlank() || r.getDescription().trim().length() > 10000) {
            throw new IllegalArgumentException("description is required (max 10000).");
        }
        if (r.getFieldValueIds() == null || r.getFieldValueIds().isEmpty() || r.getFieldValueIds().size() > 6) {
            throw new IllegalArgumentException("fieldValueIds must contain between 1 and 6 items.");
        }
        for (Long id : r.getFieldValueIds()) {
            if (id == null || id <= 0)
                throw new IllegalArgumentException("fieldValueIds contains an invalid id.");
        }
    }

    private long getCurrentUserIdFromDb() {
        String email = getAuthEmail();
        String username = getAuthUsername();

        return userRepository.findUserIdByEmail(email)
                .or(() -> userRepository.findUserIdByUsername(username))
                .orElseThrow(() -> new IllegalArgumentException("User not found in database."));
    }    private void ensureCurrentUserAllocatedToProject(long userId, long projectId) {
        if (!projectRepository.isUserAllocatedToProject(userId, projectId)) {
            throw new IllegalArgumentException("User is not allocated to this project.");
        }
    }
}