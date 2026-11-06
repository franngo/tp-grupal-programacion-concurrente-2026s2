package ar.edu.unq.implementacion;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        //String archivoCSV = "tp-grupal-pc-2026s2/src/main/java/ar/edu/unq/implementacion/poker_csv";
        String directory = args[0];
        int capacityBuffer = Integer.parseInt(args[1]);
        int amountOfWorkers = Integer.parseInt(args[2]);
        int capacityBatch = Integer.parseInt(args[3]);

        List<Batch> batches = toBatch(directory, capacityBatch);
        Buffer buffer = new Buffer(capacityBuffer);
        MonitorStatMap monitorStatMap = new MonitorStatMap();
        WorkerCounter workerCounter = new WorkerCounter(amountOfWorkers);

        // Se crea el threapool y se instancian los workers
        ThreadPool threadPool = new ThreadPool(buffer, amountOfWorkers, monitorStatMap, workerCounter);

        // Se lanzan las statstasks con un batch cada una
        //Supongo que acá habría que iniciar el timer.
        threadPool.launch(batches);

        //Barrera para esperar a todos los workers
        workerCounter.esperar();

        //Obtención de la totalidad de datos (Stats) para realizar la estadística final.
        Map<CardType, List<Stat>> statsMap = monitorStatMap.getStatsMap();

        // Calculo final de la media y dispersion
        calculateMedia(monitorStatMap);
        calculateDesviation(monitorStatMap);
        //recordar lo del timer ya iniciado acá en Main
    }

    private static void calculateMedia(MonitorStatMap monitorStatMap) {

    }

    private static void calculateDesviation(MonitorStatMap monitorStatMap) {

    }


    private static List<Batch> toBatch(String rutaCarpeta, int capacityBatch) {
        File carpeta = new File(rutaCarpeta);

        // Obtener todos los archivos CSV
        File[] archivos = carpeta.listFiles(
                (dir, nombre) -> nombre.toLowerCase().endsWith(".csv")
        );

        if (archivos == null || archivos.length == 0) {
            System.out.println("No se encontraron archivos CSV.");
        }
        int contadorArchivos = 0;

        int archivosPorLote = capacityBatch;

        List<Batch> batches = new ArrayList<>();

        while (contadorArchivos < archivos.length) {

            int archivoLoteActual = 0;

            Batch batchActual = new Batch();

            while(archivoLoteActual < archivosPorLote && contadorArchivos < archivos.length) {
                //armar Batch y sumarlo a lista
                File file = archivos[contadorArchivos];
                batchActual.addToBatch(file);
                archivoLoteActual++;
                contadorArchivos++;
            }
            batches.add(batchActual);
        }
        return batches;
    }
}
