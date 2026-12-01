package eus.ferpinan.wikimedia_eu_api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * A named item and its ranking score.
 */
@Data
@AllArgsConstructor
public class RankingEntryDto {
    private String name;
    private Double score;
}
