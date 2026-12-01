package eus.ferpinan.wikimedia_eu_api.service;

import eus.ferpinan.wikimedia_eu_api.dto.StatsDto;
import eus.ferpinan.wikimedia_eu_api.dto.RankingEntryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * Reads edit counts and ranking data from Redis for supported reporting periods.
 */
@Service
@RequiredArgsConstructor
public class WikimediaStatsService {

    private final StringRedisTemplate redis;

    /**
     * Retrieves edit counts and rankings for a calendar day.
     *
     * @param date the date used in the daily Redis keys
     * @return daily edit counts and rankings
     */
    public StatsDto getDailyStats(String date) {
        return new StatsDto(
                getEditCount("edit-stats:daily:" + date),
                getRanking("user-ranking:daily:" + date, 10),
                getRanking("article-ranking:daily:" + date, 10),
                getRanking("articles:daily:" + date, 10)
        );
    }

    /**
     * Retrieves edit counts and rankings for a calendar month.
     *
     * @param month the month used in the monthly Redis keys
     * @return monthly edit counts and rankings
     */
    public StatsDto getMonthlyStats(String month) {
        return new StatsDto(
                getEditCount("edit-stats:monthly:" + month),
                getRanking("user-ranking:monthly:" + month, 10),
                getRanking("article-ranking:monthly:" + month, 10),
                null
        );
    }

    /**
     * Retrieves edit counts and rankings for a calendar year.
     *
     * @param year the year used in the yearly Redis keys
     * @return yearly edit counts and rankings
     */
    public StatsDto getYearlyStats(String year) {
        return new StatsDto(
                getEditCount("edit-stats:yearly:" + year),
                getRanking("user-ranking:yearly:" + year, 10),
                getRanking("article-ranking:yearly:" + year, 10),
                null
        );
    }

    /**
     * Retrieves all-time edit counts and rankings.
     *
     * @return all-time edit counts and rankings
     */
    public StatsDto getAlltimeStats() {
        return new StatsDto(
                getEditCount("edit-stats:alltime"),
                getRanking("user-ranking:alltime", 10),
                getRanking("article-ranking:alltime", 10),
                null
        );
    }

    private Long getEditCount(String key) {
        String value = redis.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0L;
    }

    private List<RankingEntryDto> getRanking(String key, int limit) {
        Set<ZSetOperations.TypedTuple<String>> raw = redis.opsForZSet()
                .reverseRangeWithScores(key, 0, limit - 1L);
        if (raw == null) return List.of();
        return raw.stream()
                .map(t -> new RankingEntryDto(t.getValue(), t.getScore()))
                .toList();
    }
}
