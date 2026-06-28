package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AnalyticsSummaryResponse {

    private long registeredUsers;
    private long activeUsers;
    private long totalMessages;
    private long groupsCreated;

}
