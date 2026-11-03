package ar.edu.unq.implementacion;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Main {



    public static void main(String[] args) {
        //Buffer buffer;
        // directorio de entrada = args[0]
        // dimensionBuffer = args[1]
        // cantWorkers = args[2]
        // dimensionLote = args[3]

        //String archivoCSV = "tp-grupal-pc-2026s2/src/main/java/ar/edu/unq/implementacion/poker_csv";
        String directory = args[0];
        int capacityBuffer = Integer.parseInt(args[1]);
        int amountOfWorkers = Integer.parseInt(args[2]);
        int capacityBatch = Integer.parseInt(args[3]);
        toBatch(directory);
    }


    private static void toBatch(String rutaCarpeta) {
        File carpeta = new File(rutaCarpeta);

        // Obtener todos los archivos CSV
        File[] archivos = carpeta.listFiles(
                (dir, nombre) -> nombre.toLowerCase().endsWith(".csv")
        );

        if (archivos == null || archivos.length == 0) {
            System.out.println("No se encontraron archivos CSV.");
        }
        int contadorArchivos = 0;

        int archivosPorLote = 10;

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
    }
}
