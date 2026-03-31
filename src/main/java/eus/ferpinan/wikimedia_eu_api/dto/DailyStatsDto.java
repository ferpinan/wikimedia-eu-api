package eus.ferpinan.wikimedia_eu_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class DailyStatsDto {
    private Long editCount;
    private List<RankingEntryDto> userRanking;
    private List<RankingEntryDto> articleRanking;
    private List<RankingEntryDto> recentArticles;
}