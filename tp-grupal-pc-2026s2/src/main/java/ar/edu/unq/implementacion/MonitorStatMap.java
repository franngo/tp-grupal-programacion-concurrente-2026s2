package ar.edu.unq.implementacion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MonitorStatMap {
    Map<CardType, List<Stat>> stats;

    public MonitorStatMap() {
        this.stats = new HashMap<>();

    }

    synchronized public void addStats(Map<CardType, List<Stat>> statsFromWorker) {
        for (Map.Entry<CardType, List<Stat>> entry : statsFromWorker.entrySet()) {
            CardType cardType = entry.getKey();
            List<Stat> listStats = entry.getValue();
            // Se agregan todos los elementos de la lista del worker a la del monitor segun la carta
            stats.computeIfAbsent(cardType, key -> new ArrayList<>())
                    .addAll(listStats);
        }


        // Duda, se podria tener stats que sea Map<CardType, Stat> y que se sume a esa Stat los datos segun
        // corresponda, pero no se si afecta a la media total, o si tambien es demasiado trabajo para el monitor
    }


}
