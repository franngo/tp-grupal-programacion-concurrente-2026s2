package ar.edu.unq.implementacion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//Es un monitor. Es la estructura global donde cada StatsWorker carga los datos que obtuvo tras procesar su lote.
//Es de donde Main va a sacar los datos completos para llevar a cabo la estadística final.
public class MonitorStatMap {
    private Map<CardType, List<Stat>> statsMap;

    public MonitorStatMap() {
        statsMap = new HashMap<CardType, List<Stat>>();
        statsMap.put(CardType.CLUB, new ArrayList<Stat>());
        statsMap.put(CardType.HEART, new ArrayList<Stat>());
        statsMap.put(CardType.DIAMOND, new ArrayList<Stat>());
        statsMap.put(CardType.SPADE, new ArrayList<Stat>());
    }

    synchronized public void addStats(Map<CardType, List<Stat>> statsFromWorker) {
        for (Map.Entry<CardType, List<Stat>> entry : statsFromWorker.entrySet()) {
            CardType cardType = entry.getKey();
            List<Stat> listStats = entry.getValue();

            //Se agregan todos los Stats de la lista de un cierto palo a la lista de un cierto palo del monitor.
            statsMap.get(cardType).addAll(listStats);
        }

        // Duda, se podria tener stats que sea Map<CardType, Stat> y que se sume a esa Stat los datos segun
        // corresponda, pero no se si afecta a la media total, o si tambien es demasiado trabajo para el monitor
    }

    public synchronized Map<CardType, List<Stat>> getStatsMap() {
        return this.statsMap;
    }

}
