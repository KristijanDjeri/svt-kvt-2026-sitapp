package rs.ac.uns.ftn.sitapp.dto;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.uns.ftn.sitapp.model.enums.AnalyticsGranularity;

@Getter
@AllArgsConstructor
public class AnalyticsResponse {

    private Instant from;
    private Instant to;
    private AnalyticsGranularity granularity;
    private AnalyticsSummaryResponse summary;
    private List<AnalyticsTimeSeriesPointResponse> timeSeries;
    private List<TopUserAnalyticsResponse> topUsers;
    private List<TopGroupAnalyticsResponse> topGroups;

}
