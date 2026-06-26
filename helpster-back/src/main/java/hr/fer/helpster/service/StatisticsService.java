package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.AgentWorkloadEntry;
import hr.fer.helpster.models.AuthUser;
import hr.fer.helpster.models.FieldTicketDistribution;
import hr.fer.helpster.models.GetAgentWorkloadResponse;
import hr.fer.helpster.models.GetTicketStatusDistributionResponse;
import hr.fer.helpster.models.GetTicketsByFieldResponse;
import hr.fer.helpster.models.GetTicketsCreatedOverTimeResponse;
import hr.fer.helpster.models.GetTopTicketCreatorsResponse;
import hr.fer.helpster.models.StatisticsRequest;
import hr.fer.helpster.models.TicketCreatorEntry;
import hr.fer.helpster.models.TicketStatusCount;
import hr.fer.helpster.models.TicketsCreatedDataPoint;
import hr.fer.helpster.repository.StatisticsRepository;
import hr.fer.helpster.validator.StatisticsValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StatisticsService extends AbstractService {

    private final StatisticsRepository statisticsRepository;
    private final UserService userService;

    public GetTicketStatusDistributionResponse getTicketStatusDistribution(StatisticsRequest request) {
        StatisticsScope scope = validateAndResolveScope(request);
        List<TicketStatusCount> statuses = statisticsRepository.getTicketStatusDistribution(
                request.getProjectId(),
                request.getStartDate(),
                request.getEndDate(),
                scope.userId()
        );
        return new GetTicketStatusDistributionResponse().statuses(statuses);
    }

    public GetTicketsCreatedOverTimeResponse getTicketsCreatedOverTime(StatisticsRequest request) {
        StatisticsScope scope = validateAndResolveScope(request);
        List<TicketsCreatedDataPoint> dataPoints = statisticsRepository.getTicketsCreatedOverTime(
                request.getProjectId(),
                request.getStartDate(),
                request.getEndDate(),
                scope.userId()
        );
        return new GetTicketsCreatedOverTimeResponse().dataPoints(dataPoints);
    }

    public GetTicketsByFieldResponse getTicketsByField(StatisticsRequest request) {
        StatisticsScope scope = validateAndResolveScope(request);
        List<FieldTicketDistribution> fields = statisticsRepository.getTicketsByField(
                request.getProjectId(),
                request.getStartDate(),
                request.getEndDate(),
                scope.userId()
        );
        return new GetTicketsByFieldResponse().fields(fields);
    }

    public GetAgentWorkloadResponse getAgentWorkload(StatisticsRequest request) {
        StatisticsScope scope = validateAndResolveScope(request);
        List<AgentWorkloadEntry> agents = statisticsRepository.getAgentWorkload(
                request.getProjectId(),
                request.getStartDate(),
                request.getEndDate(),
                scope.userId()
        );
        return new GetAgentWorkloadResponse().agents(agents);
    }

    public GetTopTicketCreatorsResponse getTopTicketCreators(StatisticsRequest request) {
        StatisticsScope scope = validateAndResolveScope(request);
        List<TicketCreatorEntry> creators = statisticsRepository.getTopTicketCreators(
                request.getProjectId(),
                request.getStartDate(),
                request.getEndDate(),
                scope.userId()
        );
        return new GetTopTicketCreatorsResponse().creators(creators);
    }

    private StatisticsScope validateAndResolveScope(StatisticsRequest request) {
        StatisticsValidator.validate(request);

        AuthUser currentUser = getAuthUser();
        long currentUserId = currentUser.getId();
        long projectId = request.getProjectId();
        Long requestedUserId = request.getUserId();

        if (requestedUserId == null) {
            ensureFunction(
                    currentUserId,
                    projectId,
                    HelpsterConstants.FUNCTION_PROJECT_STATISTICS,
                    "You do not have permission to view project statistics on this project."
            );
            return new StatisticsScope(null);
        }

        if (!requestedUserId.equals(currentUserId)) {
            throw new AccessDeniedException("You can only view your own personal statistics.");
        }

        ensureFunction(
                currentUserId,
                projectId,
                HelpsterConstants.FUNCTION_MY_STATISTICS,
                "You do not have permission to view personal statistics on this project."
        );
        return new StatisticsScope(currentUserId);
    }

    private void ensureFunction(long userId, long projectId, long functionId, String message) {
        boolean hasFunction = userService.hasFunctionOnProject(userId, functionId, projectId);
        if (!hasFunction) {
            throw new AccessDeniedException(message);
        }
    }

    private record StatisticsScope(Long userId) {
    }
}
