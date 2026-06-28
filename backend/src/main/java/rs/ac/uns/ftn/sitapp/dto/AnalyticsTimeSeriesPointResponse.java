package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AnalyticsTimeSeriesPointResponse {

    private Instant periodStart;
    private long registeredUsers;
    private long activeUsers;
    private long messages;
    private long groupsCreated;

}
