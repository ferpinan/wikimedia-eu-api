package eus.ferpinan.wikimedia_eu_api.controller;

import eus.ferpinan.wikimedia_eu_api.dto.DailyStatsDto;
import eus.ferpinan.wikimedia_eu_api.service.WikimediaStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsRestController {

    private final WikimediaStatsService statsService;

    @GetMapping("/daily")
    public DailyStatsDto getDaily(
            @RequestParam(required = false) String date) {
        String target = date != null ? date : LocalDate.now().toString();
        return statsService.getDailyStats(target);
    }

    @GetMapping("/monthly")
    public DailyStatsDto getMonthly(
            @RequestParam(required = false) String month) {
        String target = month != null ? month : LocalDate.now().toString().substring(0, 7);
        return statsService.getMonthlyStats(target);
    }
}
