package eus.ferpinan.wikimedia_eu_api.config;

import eus.ferpinan.wikimedia_eu_api.dto.StatsDto;
import eus.ferpinan.wikimedia_eu_api.service.WikimediaStatsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.Message;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.broker.SimpleBrokerMessageHandler;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = StatsSubscriptionHandlerTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.data.redis.host=localhost", "spring.data.redis.port=6379"})
class StatsSubscriptionHandlerTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import({WebSocketConfig.class, StatsSubscriptionHandler.class})
    static class TestApplication {
        @Bean
        WikimediaStatsService statsService() {
            return mock(WikimediaStatsService.class);
        }
    }

    @LocalServerPort
    int port;

    @Autowired
    WikimediaStatsService statsService;

    @Autowired
    SimpMessagingTemplate brokerMessagingTemplate;

    @Autowired
    SimpleBrokerMessageHandler broker;

    private WebSocketStompClient client;
    private final List<StompSession> sessions = new ArrayList<>();

    @BeforeEach
    void setUp() {
        reset(statsService);
        when(statsService.getDailyStats(anyString())).thenReturn(stats(1));
        when(statsService.getMonthlyStats(anyString())).thenReturn(stats(2));
        when(statsService.getYearlyStats(anyString())).thenReturn(stats(3));
        when(statsService.getAlltimeStats()).thenReturn(stats(4));
        client = new WebSocketStompClient(new StandardWebSocketClient());
        StringMessageConverter converter = new StringMessageConverter();
        converter.setContentTypeResolver(null);
        client.setMessageConverter(converter);
    }

    @AfterEach
    void tearDown() {
        sessions.forEach(StompSession::disconnect);
        client.stop();
    }

    @Test
    void sendsCurrentStatsForEveryTopicOnSubscription() throws Exception {
        StompSession session = connect();
        String today = LocalDate.now().toString();

        assertSnapshot(session, "/topic/daily-stats", 1);
        assertSnapshot(session, "/topic/monthly-stats", 2);
        assertSnapshot(session, "/topic/yearly-stats", 3);
        assertSnapshot(session, "/topic/alltime-stats", 4);

        verify(statsService).getDailyStats(today);
        verify(statsService).getMonthlyStats(today.substring(0, 7));
        verify(statsService).getYearlyStats(today.substring(0, 4));
        verify(statsService).getAlltimeStats();
    }

    @Test
    void targetsOnlyNewSubscriptionAndStillReceivesBroadcastsAndReconnectSnapshots() throws Exception {
        String topic = "/topic/monthly-stats";
        StompSession first = connect();
        BlockingQueue<String> firstMessages = subscribe(first, topic);
        assertPayload(firstMessages.poll(5, TimeUnit.SECONDS), 2);

        StompSession second = connect();
        BlockingQueue<String> secondMessages = subscribe(second, topic);
        assertPayload(secondMessages.poll(5, TimeUnit.SECONDS), 2);
        assertNull(firstMessages.poll(300, TimeUnit.MILLISECONDS));

        awaitSubscribers(topic, 2);
        brokerMessagingTemplate.convertAndSend(topic, stats(9));
        assertPayload(firstMessages.poll(5, TimeUnit.SECONDS), 9);
        assertPayload(secondMessages.poll(5, TimeUnit.SECONDS), 9);

        second.disconnect();
        sessions.remove(second);
        when(statsService.getMonthlyStats(anyString())).thenReturn(stats(10));
        BlockingQueue<String> reconnectedMessages = subscribe(connect(), topic);
        assertPayload(reconnectedMessages.poll(5, TimeUnit.SECONDS), 10);
        assertNull(firstMessages.poll(300, TimeUnit.MILLISECONDS));
    }

    @Test
    void ignoresOtherDestinations() throws Exception {
        BlockingQueue<String> messages = subscribe(connect(), "/topic/other");
        assertNull(messages.poll(300, TimeUnit.MILLISECONDS));
    }

    @Test
    void targetsOnlyTheNewSubscriptionInTheSameSession() throws Exception {
        StompSession session = connect();
        BlockingQueue<String> first = subscribe(session, "/topic/daily-stats");
        assertPayload(first.poll(5, TimeUnit.SECONDS), 1);
        BlockingQueue<String> second = subscribe(session, "/topic/daily-stats");
        assertPayload(second.poll(5, TimeUnit.SECONDS), 1);
        assertNull(first.poll(300, TimeUnit.MILLISECONDS));
    }

    private StompSession connect() throws Exception {
        StompSession session = client.connectAsync("ws://localhost:" + port + "/stats-ws",
                new StompSessionHandlerAdapter() {}).get(5, TimeUnit.SECONDS);
        sessions.add(session);
        return session;
    }

    private BlockingQueue<String> subscribe(StompSession session, String destination) {
        BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        session.subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return String.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                messages.add((String) payload);
            }
        });
        return messages;
    }

    private void assertSnapshot(StompSession session, String destination, int count) throws Exception {
        assertPayload(subscribe(session, destination).poll(5, TimeUnit.SECONDS), count);
    }

    private void assertPayload(String payload, int count) {
        assertNotNull(payload);
        assertTrue(payload.contains("\"editCount\":" + count + ","), payload);
        assertTrue(payload.contains("\"userRanking\":[]"), payload);
    }

    private void awaitSubscribers(String destination, int count) throws Exception {
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headers.setDestination(destination);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (broker.getSubscriptionRegistry().findSubscriptions(message).size() < count
                && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(count, broker.getSubscriptionRegistry().findSubscriptions(message).size());
    }

    private static StatsDto stats(long count) {
        return new StatsDto(count, List.of(), List.of(), List.of());
    }
}
