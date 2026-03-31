package eus.ferpinan.wikimedia_eu_api.service;

import eus.ferpinan.wikimedia_eu_api.dto.DailyStatsDto;
import eus.ferpinan.wikimedia_eu_api.dto.RankingEntryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class WikimediaStatsService {

    private final StringRedisTemplate redis;

    public DailyStatsDto getDailyStats(String date) {
        return new DailyStatsDto(
                getEditCount("edit-stats:daily:" + date),
                getRanking("user-ranking:daily:" + date, 10),
                getRanking("article-ranking:daily:" + date, 10),
                getRanking("articles:daily:" + date, 50)
        );
    }

    public DailyStatsDto getMonthlyStats(String month) {
        return new DailyStatsDto(
                getEditCount("edit-stats:monthly:" + month),
                getRanking("user-ranking:monthly:" + month, 10),
                getRanking("article-ranking:monthly:" + month, 10),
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
