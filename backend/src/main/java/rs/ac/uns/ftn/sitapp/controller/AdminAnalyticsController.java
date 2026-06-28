package rs.ac.uns.ftn.sitapp.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.dto.AnalyticsResponse;
import rs.ac.uns.ftn.sitapp.model.enums.AnalyticsGranularity;
import rs.ac.uns.ftn.sitapp.service.AdminAnalyticsService;

@RestController
@RequestMapping("/api/admin/analytics")
@RequiredArgsConstructor
public class AdminAnalyticsController {

    private final AdminAnalyticsService adminAnalyticsService;

    @GetMapping
    public AnalyticsResponse getAnalytics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAILY") AnalyticsGranularity granularity) {
        return adminAnalyticsService.getAnalytics(from, to, granularity);
    }

}
