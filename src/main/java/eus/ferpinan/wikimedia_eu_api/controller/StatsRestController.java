package eus.ferpinan.wikimedia_eu_api.controller;

import eus.ferpinan.wikimedia_eu_api.dto.StatsDto;
import eus.ferpinan.wikimedia_eu_api.service.WikimediaStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Exposes REST endpoints for retrieving daily and monthly statistics.
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsRestController {

    private final WikimediaStatsService statsService;

    /**
     * Retrieves statistics for the requested date, or for today when omitted.
     *
     * @param date the requested date in ISO-8601 format, or {@code null} for today
     * @return the statistics for the selected date
     */
    @GetMapping("/daily")
    public StatsDto getDaily(
            @RequestParam(required = false) String date) {
        String target = date != null ? date : LocalDate.now().toString();
        return statsService.getDailyStats(target);
    }

    /**
     * Retrieves statistics for the requested month, or for the current month when omitted.
     *
     * @param month the requested month in {@code yyyy-MM} format, or {@code null} for this month
     * @return the statistics for the selected month
     */
    @GetMapping("/monthly")
    public StatsDto getMonthly(
            @RequestParam(required = false) String month) {
        String target = month != null ? month : LocalDate.now().toString().substring(0, 7);
        return statsService.getMonthlyStats(target);
    }
}
