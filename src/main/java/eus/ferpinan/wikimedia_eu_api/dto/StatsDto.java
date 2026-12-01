package eus.ferpinan.wikimedia_eu_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * Aggregated Wikimedia edit statistics and rankings for a reporting period.
 */
@Data
@AllArgsConstructor
public class StatsDto {
    private Long editCount;
    private List<RankingEntryDto> userRanking;
    private List<RankingEntryDto> articleRanking;
    private List<RankingEntryDto> recentArticles;
}