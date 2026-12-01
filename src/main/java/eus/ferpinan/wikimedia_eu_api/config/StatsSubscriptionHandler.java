package eus.ferpinan.wikimedia_eu_api.config;

import eus.ferpinan.wikimedia_eu_api.dto.StatsDto;
import eus.ferpinan.wikimedia_eu_api.service.WikimediaStatsService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.time.LocalDate;
import java.util.function.Supplier;

/**
 * Sends an initial snapshot when a client subscribes to a statistics topic.
 *
 * <p>The snapshot is read from Redis and sent directly to the requesting session and
 * subscription, without broadcasting it to other subscribers. Subsequent updates are
 * published separately by the statistics scheduler. A new subscription after a
 * reconnection receives another snapshot.
 */
@Component
public class StatsSubscriptionHandler {

    private final WikimediaStatsService statsService;
    private final SimpMessagingTemplate clientMessagingTemplate;

    /**
     * Creates a handler that uses the broker's message converter for direct client messages.
     *
     * @param statsService service used to retrieve the current statistics
     * @param clientOutboundChannel channel used to send messages to WebSocket clients
     * @param brokerMessagingTemplate template providing the broker's message converter
     */
    public StatsSubscriptionHandler(WikimediaStatsService statsService,
                                    @Qualifier("clientOutboundChannel") MessageChannel clientOutboundChannel,
                                    SimpMessagingTemplate brokerMessagingTemplate) {
        this.statsService = statsService;
        this.clientMessagingTemplate = new SimpMessagingTemplate(clientOutboundChannel);
        this.clientMessagingTemplate.setMessageConverter(brokerMessagingTemplate.getMessageConverter());
    }

    /**
     * Sends a snapshot for a daily, monthly, yearly, or all-time statistics subscription.
     *
     * <p>Calendar periods use the application server's local date. Events for other
     * destinations or without a destination, session ID, or subscription ID are ignored.
     *
     * @param event STOMP subscription event containing the destination and client identifiers
     */
    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {
        SimpMessageHeaderAccessor subscription = SimpMessageHeaderAccessor.wrap(event.getMessage());
        String destination = subscription.getDestination();
        String sessionId = subscription.getSessionId();
        String subscriptionId = subscription.getSubscriptionId();
        if (destination == null || sessionId == null || subscriptionId == null) {
            return;
        }

        LocalDate today = LocalDate.now();
        Supplier<StatsDto> snapshot = switch (destination) {
            case "/topic/daily-stats" -> () -> statsService.getDailyStats(today.toString());
            case "/topic/monthly-stats" -> () -> statsService.getMonthlyStats(today.toString().substring(0, 7));
            case "/topic/yearly-stats" -> () -> statsService.getYearlyStats(today.toString().substring(0, 4));
            case "/topic/alltime-stats" -> statsService::getAlltimeStats;
            default -> null;
        };
        if (snapshot == null) {
            return;
        }

        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headers.setSessionId(sessionId);
        headers.setSubscriptionId(subscriptionId);
        headers.setLeaveMutable(true);
        clientMessagingTemplate.convertAndSend(destination, snapshot.get(), headers.getMessageHeaders());
    }
}
