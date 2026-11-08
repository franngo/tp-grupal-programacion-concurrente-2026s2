package ar.edu.unq.implementacion;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        System.out.println("Iniciando el programa...");

        //String archivoCSV = "tp-grupal-pc-2026s2/src/main/java/ar/edu/unq/implementacion/poker_csv";
        String directory = args[0];
        int capacityBuffer = Integer.parseInt(args[1]);
        int amountOfWorkers = Integer.parseInt(args[2]);
        int capacityBatch = Integer.parseInt(args[3]);

        Buffer buffer = new Buffer(capacityBuffer);
        MonitorStatMap monitorStatMap = new MonitorStatMap();
        WorkerCounter workerCounter = new WorkerCounter(amountOfWorkers);

        //Se crea el ThreadPool y se instancian los StatsWorkers.
        ThreadPool threadPool = new ThreadPool(buffer, amountOfWorkers, monitorStatMap, workerCounter);

        //Se crean los Batches a procesar.
        List<Batch> batches = toBatch(directory, capacityBatch);

        //Se lanzan las StatsTask, cada una con un Batch asociado.
        //Supongo que acá habría que iniciar el timer.
        long inicio = System.nanoTime();
        for (Batch batch : batches) {
            threadPool.launch(new StatsTask(batch, monitorStatMap));
        }

        System.out.println("Se inicia la empastillacion...");

        //Se le pide al ThreadPool que, luego de que los StatsWorkers terminen las tareas dadas, estos sean dados de baja.
        threadPool.stop();
        System.out.println("Esperando en la barrera ...");

        //Barrera para esperar a que terminen todos los StatsWorkers.
        workerCounter.esperar();

        //Obtención de la totalidad de datos (Stats) para realizar la estadística final.
        Map<CardType, List<Stat>> statsMap = monitorStatMap.getStatsMap();

        //Estructura donde vamos a guardar las estadísticas finales obtenidas por palo, las cuales después vamos a escribir.
        List<Map<String, Object>> datosPorPalo = new ArrayList<Map<String, Object>>();

        for (Map.Entry<CardType, List<Stat>> entry : statsMap.entrySet()) {
            //Cálculo final de la media y desvío estándar POR PALO
            CardType cardType = entry.getKey();
            List<Stat> listStats = entry.getValue();

            //Para el palo actual, vamos a calcular la cantidad de archivos, la cantidad de IEI, la media y el desvío estándar en base a los Stats asociados.
            long archivos = calculateFiles(listStats);
            long intervalos = calculateIei(listStats);
            double media = calculateMedia(listStats, intervalos);
            double deviation = calculateDeviation(listStats, intervalos, media);

            //Hacemos el formateo de los doubles a 6 decimales exactos.
            String mediaFormateada = String.format(java.util.Locale.US, "%.6f", media);
            String deviationFormateada = String.format(java.util.Locale.US, "%.6f", deviation);

            Map<String, Object> datosPaloActual = new HashMap<String, Object>();
            datosPaloActual.put("cardType", cardType);
            datosPaloActual.put("archivos", archivos);
            datosPaloActual.put("intervalos", intervalos);
            datosPaloActual.put("media", media);
            datosPaloActual.put("deviation", deviation);

            datosPorPalo.add(datosPaloActual);
        }

        //Creación y escritura del archivo de salida resultados.csv

        File carpetaPadre = new File(directory).getAbsoluteFile().getParentFile();
        File carpetaResultados = new File(carpetaPadre, "resultados");

        //mkdirs() crea la carpeta si no existe (devuelve false si ya existía, así que verificamos con isDirectory()).
        if (!carpetaResultados.mkdirs() && !carpetaResultados.isDirectory()) {
            throw new RuntimeException("No se pudo crear la carpeta de resultados: " + carpetaResultados.getAbsolutePath());
        }

        File archivoResultados = new File(carpetaResultados, "resultados.csv");

        //Acá hacemos un "try-with-resources", que sirve para crear recursos que tienen que ser cerrados al finalizar el bloque
        try (PrintWriter writer = new PrintWriter(new FileWriter(archivoResultados))) {

            //La primera línea de resultados.csv es el header
            writer.println("clase,archivos,intervalos,media_us,std_us");

            for (Map<String, Object> datosDePalo : datosPorPalo) {
                //Agregamos la línea a resultados.csv con los datos de este palo (con el formato: clase,archivos,intervalos,media_us,std_us)

                CardType cardType = (CardType) datosDePalo.get("cardType");
                long archivos = (CardType) datosDePalo.get("cardType");
                long intervalos = (CardType) datosDePalo.get("cardType");
                double media = (CardType) datosDePalo.get("cardType");
                CardType cardType = (CardType) datosDePalo.get("cardType");


                //Hacemos el formateo de los doubles a 6 decimales exactos.
                String mediaFormateada = String.format(java.util.Locale.US, "%.6f", media);
                String deviationFormateada = String.format(java.util.Locale.US, "%.6f", deviation);

                writer.printf(java.util.Locale.US, "%s,%d,%d,%s,%s%n",
                        datosDePalo.get("cardType"),
                        datosDePalo.get("archivos"),
                        datosDePalo.get("intervalos"),
                        mediaFormateada,
                        deviationFormateada
                );
            }

            //recordar lo de parar el timer ya iniciado acá en Main ¿¿Dónde hay que anunciar ese tiempo?? ¿Un console.log?
            long fin = System.nanoTime();
            long duracionNs = fin - inicio;

            double duracionMs = duracionNs / 1_000_000.0;
            double duracionSeg = duracionNs / 1_000_000_000.0;

            System.out.printf(java.util.Locale.US, "Tiempo total: %.3f ms (%.3f s)%n", duracionMs, duracionSeg);

        } catch(IOException e) {
            throw new RuntimeException("Error al crear o escribir el archivo de salida resultados.csv");
        }


//        File carpetaPadre = new File(directory).getAbsoluteFile().getParentFile();
//        File carpetaResultados = new File(carpetaPadre, "resultados");
//
//        //mkdirs() crea la carpeta si no existe (devuelve false si ya existía, así que verificamos con isDirectory()).
//        if (!carpetaResultados.mkdirs() && !carpetaResultados.isDirectory()) {
//            throw new RuntimeException("No se pudo crear la carpeta de resultados: " + carpetaResultados.getAbsolutePath());
//        }
//
//        File archivoResultados = new File(carpetaResultados, "resultados.csv");
//
//        //Acá hacemos un "try-with-resources", que sirve para crear recursos que tienen que ser cerrados al finalizar el bloque
//        try (PrintWriter writer = new PrintWriter(new FileWriter(archivoResultados))) {
//            //Cálculo final de la media y desvío estándar POR PALO y creación del archivo resultados.csv de salida
//
//            //La primera línea de resultados.csv es el header
//            writer.println("clase,archivos,intervalos,media_us,std_us");
//
//            for (Map.Entry<CardType, List<Stat>> entry : statsMap.entrySet()) {
//                CardType cardType = entry.getKey();
//                List<Stat> listStats = entry.getValue();
//
//                //Para el palo actual, vamos a calcular la cantidad de archivos, la cantidad de IEI, la media y el desvío estándar en base a los Stats asociados.
//                long archivos = calculateFiles(listStats);
//                long intervalos = calculateIei(listStats);
//                double media = calculateMedia(listStats, intervalos);
//                double deviation = calculateDeviation(listStats, intervalos, media);
//
//                //Agregamos la línea a resultados.csv con los datos de este palo (con el formato: clase,archivos,intervalos,media_us,std_us)
//
//                //Hacemos el formateo de los doubles a 6 decimales exactos.
//                String mediaFormateada = String.format(java.util.Locale.US, "%.6f", media);
//                String deviationFormateada = String.format(java.util.Locale.US, "%.6f", deviation);
//
//                writer.printf(java.util.Locale.US, "%s,%d,%d,%s,%s%n",
//                        cardType.name().toLowerCase(),
//                        archivos,
//                        intervalos,
//                        mediaFormateada,
//                        deviationFormateada
//                );
//            }
//
//            //recordar lo de parar el timer ya iniciado acá en Main ¿¿Dónde hay que anunciar ese tiempo?? ¿Un console.log?
//            long fin = System.nanoTime();
//            long duracionNs = fin - inicio;
//
//            double duracionMs = duracionNs / 1_000_000.0;
//            double duracionSeg = duracionNs / 1_000_000_000.0;
//
//            System.out.printf(java.util.Locale.US, "Tiempo total: %.3f ms (%.3f s)%n", duracionMs, duracionSeg);
//
//        } catch(IOException e) {
//            throw new RuntimeException("Error al crear o escribir el archivo de salida resultados.csv");
//        }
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

    private static long calculateFiles(List<Stat> stats) {
        return stats.size();
    }

    private static long calculateIei(List<Stat> stats) {
        long cantidadDeIeiTotal = 0;

        for(Stat stat : stats) {
            cantidadDeIeiTotal += stat.getCantidadDeIei();
        }

        return cantidadDeIeiTotal;
    }

    //Como antes ya calculé la cantidad de IEI total entre todos los Stats del palo, la paso por parámetro así no tengo que calcularla de vuelta.
    private static double calculateMedia(List<Stat> stats, long cantidadDeIeiTotal) {
        double sumaDeIeiTotal = 0;

        for(Stat stat : stats) {
            sumaDeIeiTotal += stat.getSumaDeIei();
        }

        //Manejo de caso borde donde no había ningún IEI para ese palo.
        if (cantidadDeIeiTotal == 0) return 0.0;

        //suma de todos los ms / suma de todos los ns , siendo m la suma de los IEI de un Stat y n la cantidad de IEI de un Stat.
        return sumaDeIeiTotal / cantidadDeIeiTotal;
        //faltaría redondear a 6 dígitos decimales
    }

    private static double calculateDeviation(List<Stat> stats, long cantidadDeIeiTotal, double media) {
        double sumaDeCuadradosDeIeiTotal = 0;

        for(Stat stat : stats) {
            sumaDeCuadradosDeIeiTotal += stat.getSumaDeCuadradosDeIei();
        }

        //Manejo de caso borde donde no había ningún IEI para ese palo.
        if (cantidadDeIeiTotal == 0) return 0.0;

        /*raíz cuadrada de ( suma de todos los ps / suma de todos los ns - u al cuadrado ), siendo u la media calculada anteriormente,
        p la suma de cuadrados de los IEI de un Stat y n la cantidad de IEI de un Stat.*/
        return Math.sqrt((sumaDeCuadradosDeIeiTotal / cantidadDeIeiTotal) - (media * media));
        //faltaría redondear a 6 dígitos decimales
    }

}
