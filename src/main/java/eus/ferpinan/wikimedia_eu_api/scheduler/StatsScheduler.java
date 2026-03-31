package eus.ferpinan.wikimedia_eu_api.scheduler;

import eus.ferpinan.wikimedia_eu_api.service.WikimediaStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class StatsScheduler {

    private final SimpMessagingTemplate messagingTemplate;
    private final WikimediaStatsService statsService;

    @Scheduled(fixedDelay = 5000)
    public void pushDailyStats() {
        String today = LocalDate.now().toString();
        messagingTemplate.convertAndSend("/topic/daily-stats", statsService.getDailyStats(today));
    }
}
