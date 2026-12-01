package eus.ferpinan.wikimedia_eu_api.scheduler;

import eus.ferpinan.wikimedia_eu_api.service.WikimediaStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Publishes periodic statistics updates to the corresponding WebSocket topics.
 */
@Component
@RequiredArgsConstructor
public class StatsScheduler {

    private final SimpMessagingTemplate messagingTemplate;
    private final WikimediaStatsService statsService;

    /**
     * Publishes the current day's statistics to the daily statistics topic.
     */
    @Scheduled(fixedDelay = 5000)
    public void pushDailyStats() {
        String today = LocalDate.now().toString();
        messagingTemplate.convertAndSend("/topic/daily-stats", statsService.getDailyStats(today));
    }

    /**
     * Publishes the current month's statistics to the monthly statistics topic.
     */
    @Scheduled(fixedDelay = 60000)
    public void pushMonthlyStats() {
        String month = LocalDate.now().toString().substring(0, 7);
        messagingTemplate.convertAndSend("/topic/monthly-stats", statsService.getMonthlyStats(month));
    }

    /**
     * Publishes the current year's statistics to the yearly statistics topic.
     */
    @Scheduled(fixedDelay = 60000)
    public void pushYearlyStats() {
        String year = LocalDate.now().toString().substring(0, 4);
        messagingTemplate.convertAndSend("/topic/yearly-stats", statsService.getYearlyStats(year));
    }

    /**
     * Publishes all-time statistics to the all-time statistics topic.
     */
    @Scheduled(fixedDelay = 60000)
    public void pushAlltimeStats() {
        messagingTemplate.convertAndSend("/topic/alltime-stats", statsService.getAlltimeStats());
    }
}
