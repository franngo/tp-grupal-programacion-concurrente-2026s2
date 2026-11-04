package ar.edu.unq.implementacion;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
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

            String fileName = file.getName();
            //guardar en estructura local (en donde corresponde según su palo)
        }
        //guardar toda la estructura local en estructura global (monitor)
    }

    public void procesarArchivo(File archivo) {
        //Acá hacemos un "try-with-resources", que sirve para crear recursos que tienen que ser cerrados al finalizar el bloque
        try (BufferedReader br = new BufferedReader(new FileReader(archivo))) {
            String linea;

            //Descartamos el encabezado
            String encabezado = br.readLine();

            //Si la primera línea post encabezado es vacía, significa que el archivo no tiene ningún IEI, por lo que no hay nada por procesar
            String primeraLineaDatos = br.readLine();
            if (primeraLineaDatos == null) return; // haríamos return o devolveríamos un Stat vacío? Pensar

            long primerTimestamp = this.extraerTimestamp(primeraLineaDatos);

            // Ahora procesamos el resto de las líneas del archivos para calcular los IEI y los datos requeridos.
            //esto falta implementarlo
            while ((linea = br.readLine()) != null) {
                long timestampActual = extraerTimestamp(linea);

                // Cálculo del Inter-Event Interval (IEI)
                long iei = timestampActual - primerTimestamp;

                // Acumular los datos (suma, cantidad, suma de cuadrados)

                primerTimestamp = timestampActual;
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Map<CardType, List<Stat>> estructuraDatosIntermedia() {
        Map<CardType, List<Stat>> statsMap = new HashMap<CardType, List<Stat>>();
        statsMap.put(CardType.CLUB, new ArrayList<Stat>());
        statsMap.put(CardType.HEART, new ArrayList<Stat>());
        statsMap.put(CardType.DIAMOND, new ArrayList<Stat>());
        statsMap.put(CardType.SPADE, new ArrayList<Stat>());
        return statsMap;
    }

    //implementar
    private long extraerTimestamp(String primeraLineaDatos) {
        return 0L;
    }
}

