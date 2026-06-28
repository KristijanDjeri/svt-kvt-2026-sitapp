package rs.ac.uns.ftn.sitapp.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AnalyticsResponse;
import rs.ac.uns.ftn.sitapp.dto.AnalyticsSummaryResponse;
import rs.ac.uns.ftn.sitapp.dto.AnalyticsTimeSeriesPointResponse;
import rs.ac.uns.ftn.sitapp.model.enums.AnalyticsGranularity;
import rs.ac.uns.ftn.sitapp.repository.AdminAnalyticsRepository;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private static final int TOP_LIST_LIMIT = 10;
    private static final int MAX_RANGE_DAYS = 730;

    private final AdminAnalyticsRepository adminAnalyticsRepository;

    public AnalyticsResponse getAnalytics(
            LocalDate from,
            LocalDate to,
            AnalyticsGranularity granularity) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date range");
        }

        if (ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date range is too large");
        }

        Instant fromInstant = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toExclusive = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        AnalyticsSummaryResponse summary = new AnalyticsSummaryResponse(
                adminAnalyticsRepository.countRegisteredUsers(fromInstant, toExclusive),
                adminAnalyticsRepository.countActiveUsers(fromInstant, toExclusive),
                adminAnalyticsRepository.countMessages(fromInstant, toExclusive),
                adminAnalyticsRepository.countGroupsCreated(fromInstant, toExclusive));

        Map<Instant, Long> registeredByPeriod = adminAnalyticsRepository.registeredUsersByPeriod(
                fromInstant, toExclusive, granularity);
        Map<Instant, Long> activeByPeriod = adminAnalyticsRepository.activeUsersByPeriod(
                fromInstant, toExclusive, granularity);
        Map<Instant, Long> messagesByPeriod = adminAnalyticsRepository.messagesByPeriod(
                fromInstant, toExclusive, granularity);
        Map<Instant, Long> groupsByPeriod = adminAnalyticsRepository.groupsCreatedByPeriod(
                fromInstant, toExclusive, granularity);

        Set<Instant> periodStarts = new LinkedHashSet<>();
        periodStarts.addAll(registeredByPeriod.keySet());
        periodStarts.addAll(activeByPeriod.keySet());
        periodStarts.addAll(messagesByPeriod.keySet());
        periodStarts.addAll(groupsByPeriod.keySet());

        List<AnalyticsTimeSeriesPointResponse> timeSeries = new ArrayList<>();
        for (Instant periodStart : periodStarts.stream().sorted().toList()) {
            timeSeries.add(new AnalyticsTimeSeriesPointResponse(
                    periodStart,
                    registeredByPeriod.getOrDefault(periodStart, 0L),
                    activeByPeriod.getOrDefault(periodStart, 0L),
                    messagesByPeriod.getOrDefault(periodStart, 0L),
                    groupsByPeriod.getOrDefault(periodStart, 0L)));
        }

        return new AnalyticsResponse(
                fromInstant,
                to.atStartOfDay(ZoneOffset.UTC).toInstant(),
                granularity,
                summary,
                timeSeries,
                adminAnalyticsRepository.findTopUsers(fromInstant, toExclusive, TOP_LIST_LIMIT),
                adminAnalyticsRepository.findTopGroups(fromInstant, toExclusive, TOP_LIST_LIMIT));
    }

}
