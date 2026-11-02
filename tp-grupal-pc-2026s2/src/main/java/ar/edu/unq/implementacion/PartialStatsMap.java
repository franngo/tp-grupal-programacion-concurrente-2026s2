package ar.edu.unq.implementacion;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PartialStatsMap {
    Map<CardType, List<PartialStat>> statsMap= new HashMap<>();

    public PartialStatsMap() {
        statsMap.put(CardType.CLUB, List.of());
        statsMap.put(CardType.HEART, List.of());
        statsMap.put(CardType.DIAMOND, List.of());
        statsMap.put(CardType.SPADE, List.of());
    }

    public void addStat(CardType cardType, PartialStat partialStat) {
        statsMap.get(cardType).add(partialStat);
    }
}
