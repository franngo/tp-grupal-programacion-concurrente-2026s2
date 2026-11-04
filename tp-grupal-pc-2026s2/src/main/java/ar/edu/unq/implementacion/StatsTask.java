package ar.edu.unq.implementacion;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatsTask extends Task {
    //PartialStat partialStat = new PartialStat(); No sé bien cómo se usa esta estructura. De momento, la comento.
    // Debe tener una variable para guardar el resultado parcial luego que se ejecuta run()

    Batch batch;

    public StatsTask(Batch batch) {
        this.batch = batch;
    }

    public void run() {
        // Procesar lote, y guardar en estructura segun corresponda
        // el tipo de archivo del lote

        Map<CardType, List<Stat>> statsMap = this.estructuraDatosIntermedia();

        for (File file : batch.files()) {
            //leer
            //calcular los 3 datos
            //guardar en estructura local
        }
        //guardar toda la estructura local en estructura global
    }

    private Map<CardType, List<Stat>> estructuraDatosIntermedia() {
        Map<CardType, List<Stat>> statsMap = new HashMap<CardType, List<Stat>>();
        statsMap.put(CardType.CLUB, List.of());
        statsMap.put(CardType.HEART, List.of());
        statsMap.put(CardType.DIAMOND, List.of());
        statsMap.put(CardType.SPADE, List.of());
        return statsMap;
    }
}

