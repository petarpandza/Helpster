package hr.fer.helpster.service;

import hr.fer.helpster.models.WorklogResponse;
import hr.fer.helpster.repository.WorklogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorklogService {

    private final WorklogRepository worklogRepository;

    public List<WorklogResponse> getWorklogByTicket(long ticketId) {
        if (ticketId <= 0)
            throw new IllegalArgumentException("Invalid ticket id.");
        return worklogRepository.getWorklogByTicket(ticketId);
    }
}
