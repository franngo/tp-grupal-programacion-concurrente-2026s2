package ar.edu.unq.implementacion;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Atencion, el siguiente test exige al procesador.


/*
 * QUÉ SE INTENTA TESTEAR
 * ----------------------
 * Este test mide cómo cambia el tiempo de ejecución del Main al variar tres
 * parámetros: el tamaño del buffer, el tamaño del lote (batch) y la cantidad
 * de workers (1 worker equivale a la versión secuencial). Además verifica que,
 * sin importar la combinación, el resultados.csv sea igual al de una ejecución
 * de referencia (1 worker, lote 1), es decir, que la concurrencia no altere el
 * resultado.
 *
 * POR QUÉ SE REPITE CADA MEDICIÓN
 * -------------------------------
 * - Una sola ejecución tiene ruido (planificador del SO, otros procesos,
 *   frecuencia de la CPU). Repitiendo se puede usar la mediana y medir el desvío
 *   para saber cuánto confiar en el número.
 * - Los errores de concurrencia (carreras, deadlocks) no son determinísticos:
 *   pueden aparecer solo en algunas ejecuciones. Cada repetición se verifica,
 *   así que más repeticiones aumentan la chance de detectarlos.
 *
 * CÓMO SE MIDE
 * ------------
 * - Cada ejecución corre en una JVM nueva, para que todas partan igual.
 * - Para cada buffer, las combinaciones de lote y workers se repiten en orden
 *   aleatorio, para que la deriva de la máquina afecte a todas por igual.
 * - Al final se imprime una tabla con todos los datos.
 */
class MainConcurrenciaLoteExtensoTest {

    private static final Path ORIGEN =
            Paths.get("src/test/java/ar/edu/unq/implementacion/poker_csv_large");

    private static final int TIMEOUT_SEGUNDOS = 30;
    private static final String PREFIJO_TIEMPO = "TIEMPO_NS=";

    private static final int[] TAMANOS_BUFFER = {2, 4, 6, 8, 10, 12};
    private static final int[] TAMANOS_LOTE = {1, 16, 32, 64, 130};
    private static final int[] CANTIDAD_WORKERS = {1, 4, 8, 16};
    private static final int REPETICIONES = 10;

    // Colores ANSI de la consola (se desactivan si existe la variable NO_COLOR)
    private static final boolean COLORES = System.getenv("NO_COLOR") == null;
    private static final String RESET = "\u001B[0m";
    private static final String NEGRITA = "\u001B[1m";
    private static final String MAGENTA = "\u001B[35m"; // buffer
    private static final String CIAN = "\u001B[36m";    // workers
    private static final String AMARILLO = "\u001B[33m"; // batch
    private static final String VERDE = "\u001B[32m";   // tiempos

    @TempDir
    Path tmp;

    private Path carpetaDatos;

    /** Filas del CSV de salida (por clase) y duración de una ejecución. */
    private static class Resultado {
        final Map<String, String[]> filas;
        final long nanos;

        Resultado(Map<String, String[]> filas, long nanos) {
            this.filas = filas;
            this.nanos = nanos;
        }
    }

    /** Una fila de la tabla final. */
    private static class FilaFinal {
        final int buffer;
        final int batch;
        final int workers;
        final double medianaMs;
        final double mediaMs;
        final double desvioMs;

        FilaFinal(int buffer, int batch, int workers, double medianaMs, double mediaMs, double desvioMs) {
            this.buffer = buffer;
            this.batch = batch;
            this.workers = workers;
            this.medianaMs = medianaMs;
            this.mediaMs = mediaMs;
            this.desvioMs = desvioMs;
        }
    }

    /**
     * Programa que se lanza en cada JVM nueva: corre el Main, mide solo su
     * duración (sin el arranque de la JVM) e imprime el tiempo en la última línea.
     */
    public static class Lanzador {
        public static void main(String[] args) throws Exception {
            long inicio = System.nanoTime();
            Main.main(args);
            System.out.println(PREFIJO_TIEMPO + (System.nanoTime() - inicio));
        }
    }

    /** Copia los CSV a una carpeta temporal para no modificar el proyecto. */
    @BeforeEach
    void prepararDatos() throws IOException {
        carpetaDatos = tmp.resolve("poker_csv");
        Files.createDirectories(carpetaDatos);
        try (Stream<Path> archivos = Files.list(ORIGEN)) {
            for (Path p : archivos.filter(f -> f.toString().toLowerCase().endsWith(".csv"))
                    .collect(Collectors.toList())) {
                Files.copy(p, carpetaDatos.resolve(p.getFileName()));
            }
        }
    }

    /**
     * Corre el Main en una JVM nueva (con timeout) y devuelve las filas de
     * resultados.csv y el tiempo que tardó. La salida del Main solo se muestra si falla.
     */
    private Resultado ejecutar(int buffer, int workers, int batch) throws IOException, InterruptedException {
        Path csv = tmp.resolve("resultados").resolve("resultados.csv");
        Files.deleteIfExists(csv);

        Path java = Paths.get(System.getProperty("java.home"), "bin", "java");
        Path log = tmp.resolve("salida.log");
        ProcessBuilder pb = new ProcessBuilder(
                java.toString(),
                "-cp", System.getProperty("java.class.path"),
                Lanzador.class.getName(),
                carpetaDatos.toString(),
                String.valueOf(buffer),
                String.valueOf(workers),
                String.valueOf(batch));
        pb.redirectErrorStream(true);
        pb.redirectOutput(log.toFile());

        Process proceso = pb.start();
        if (!proceso.waitFor(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)) {
            proceso.destroyForcibly();
            fail("Se colgó con buffer=" + buffer + " workers=" + workers + " batch=" + batch);
        }

        List<String> salida = Files.readAllLines(log);
        assertEquals(0, proceso.exitValue(), "El Main terminó con error:\n" + String.join("\n", salida));

        long nanos = -1;
        for (String linea : salida) {
            if (linea.startsWith(PREFIJO_TIEMPO)) {
                nanos = Long.parseLong(linea.substring(PREFIJO_TIEMPO.length()));
            }
        }
        assertTrue(nanos >= 0, "No se pudo leer el tiempo de ejecución");
        assertTrue(Files.exists(csv), "No se generó resultados.csv");

        List<String> lineas = Files.readAllLines(csv);
        assertEquals("clase,archivos,intervalos,media_us,std_us", lineas.get(0));

        Map<String, String[]> filas = new TreeMap<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] campos = linea.split(",");
            filas.put(campos[0], campos);
        }
        return new Resultado(filas, nanos);
    }

    /**
     * Archivos e intervalos deben ser iguales; media y desvío, iguales con una
     * tolerancia pequeña (el orden de suma puede cambiar los últimos decimales).
     */
    private static void compararConReferencia(Map<String, String[]> esperado, Map<String, String[]> actual,
                                              int buffer, int workers, int batch) {
        String contexto = " (buffer=" + buffer + ", workers=" + workers + ", batch=" + batch + ")";
        assertEquals(esperado.keySet(), actual.keySet(), "clases" + contexto);
        for (String clase : esperado.keySet()) {
            assertEquals(esperado.get(clase)[1], actual.get(clase)[1], "archivos de " + clase + contexto);
            assertEquals(esperado.get(clase)[2], actual.get(clase)[2], "intervalos de " + clase + contexto);
            assertEquals(Double.parseDouble(esperado.get(clase)[3]),
                    Double.parseDouble(actual.get(clase)[3]), 1e-3, "media de " + clase + contexto);
            assertEquals(Double.parseDouble(esperado.get(clase)[4]),
                    Double.parseDouble(actual.get(clase)[4]), 1e-3, "desvío de " + clase + contexto);
        }
    }

    @Test
    void comoCambianLosTiemposSegunBufferWorkersYLote() throws IOException, InterruptedException {
        System.out.println(color(NEGRITA, "=== Entorno de medición ==="));
        System.out.println("Núcleos disponibles: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Java: " + System.getProperty("java.version"));
        System.out.println("Repeticiones por combinación: " + REPETICIONES);

        List<FilaFinal> filasFinales = new ArrayList<>();
        // Mejor speedup (sin contar 1 worker) de cada buffer
        List<String> mejores = new ArrayList<>();

        for (int buffer : TAMANOS_BUFFER) {
            System.out.println();
            System.out.println(color(NEGRITA + MAGENTA, "##########################################################"));
            System.out.println(color(NEGRITA + MAGENTA, "#  CAMBIO DE BUFFER: las siguientes pruebas usan buffer=" + buffer));
            System.out.println(color(NEGRITA + MAGENTA, "##########################################################"));

            Map<Integer, Map<Integer, List<Long>>> tiempos = medirBuffer(buffer);
            imprimirTablas(buffer, tiempos);
            agregarFilasFinales(buffer, tiempos, filasFinales);
            mejores.add(mejorSpeedup(buffer, tiempos));
        }

        imprimirTablaFinal(filasFinales);

        System.out.println();
        System.out.println(color(NEGRITA, "=== Mejor speedup por buffer (respecto de 1 worker, mismo lote) ==="));
        System.out.println(String.format(Locale.ROOT, "%-8s %10s %9s %7s", "buffer", "speedup", "workers", "batch"));
        mejores.forEach(System.out::println);
    }

    /** Mide todas las combinaciones de lote y workers para un buffer. */
    private Map<Integer, Map<Integer, List<Long>>> medirBuffer(int buffer)
            throws IOException, InterruptedException {
        // Referencia (1 worker, lote 1): no se mide, solo define el resultado esperado
        Map<String, String[]> referencia = ejecutar(buffer, 1, 1).filas;

        // Combinaciones {lote, workers}
        List<int[]> combinaciones = new ArrayList<>();
        for (int lote : TAMANOS_LOTE) {
            for (int workers : CANTIDAD_WORKERS) {
                combinaciones.add(new int[]{lote, workers});
            }
        }

        // tiempos.get(lote).get(workers) = tiempos de cada repetición
        Map<Integer, Map<Integer, List<Long>>> tiempos = new TreeMap<>();
        for (int[] c : combinaciones) {
            tiempos.computeIfAbsent(c[0], k -> new TreeMap<>()).put(c[1], new ArrayList<>());
        }

        // En cada repetición se recorren todas las combinaciones en orden aleatorio
        Random azar = new Random(42 + buffer);
        for (int rep = 1; rep <= REPETICIONES; rep++) {
            List<int[]> orden = new ArrayList<>(combinaciones);
            Collections.shuffle(orden, azar);
            for (int[] c : orden) {
                int lote = c[0];
                int workers = c[1];
                Resultado r = ejecutar(buffer, workers, lote);
                compararConReferencia(referencia, r.filas, buffer, workers, lote);
                tiempos.get(lote).get(workers).add(r.nanos);
                System.out.println(String.format(Locale.ROOT,
                        "[repetición %d/%d] buffer=%s batch=%s workers=%s -> %s",
                        rep, REPETICIONES,
                        color(MAGENTA, String.valueOf(buffer)),
                        color(AMARILLO, String.valueOf(lote)),
                        color(CIAN, String.valueOf(workers)),
                        color(VERDE, String.format(Locale.ROOT, "%.2f ms", r.nanos / 1e6))));
            }
        }
        return tiempos;
    }

    /** Imprime las tablas de mediana, desvío y speedup (filas: lote, columnas: workers). */
    private static void imprimirTablas(int buffer, Map<Integer, Map<Integer, List<Long>>> tiempos) {
        System.out.println();
        System.out.println(color(NEGRITA + MAGENTA, "=== Buffer " + buffer + ": mediana del tiempo (ms) ==="));
        imprimirTabla(tiempos, (lote, workers) ->
                mediana(tiempos.get(lote).get(workers)) / 1e6, "%10.2f");

        System.out.println();
        System.out.println(color(NEGRITA + MAGENTA, "=== Buffer " + buffer + ": desvío estándar (ms) ==="));
        imprimirTabla(tiempos, (lote, workers) ->
                desvio(tiempos.get(lote).get(workers)) / 1e6, "%10.2f");

        System.out.println();
        System.out.println(color(NEGRITA + MAGENTA,
                "=== Buffer " + buffer + ": speedup respecto de 1 worker (mismo lote) ==="));
        imprimirTabla(tiempos, (lote, workers) ->
                mediana(tiempos.get(lote).get(1)) / mediana(tiempos.get(lote).get(workers)), "%9.2fx");
    }

    private interface Valor {
        double de(int lote, int workers);
    }

    private static void imprimirTabla(Map<Integer, Map<Integer, List<Long>>> tiempos, Valor valor, String formato) {
        StringBuilder encabezado = new StringBuilder(String.format(Locale.ROOT, "%-8s", "batch"));
        for (int workers : CANTIDAD_WORKERS) {
            encabezado.append(color(CIAN, String.format(Locale.ROOT, "%10s", workers + " w")));
        }
        System.out.println(encabezado);
        for (int lote : tiempos.keySet()) {
            StringBuilder fila = new StringBuilder(
                    color(AMARILLO, String.format(Locale.ROOT, "%-8d", lote)));
            for (int workers : CANTIDAD_WORKERS) {
                fila.append(String.format(Locale.ROOT, formato, valor.de(lote, workers)));
            }
            System.out.println(fila);
        }
    }

    /** Guarda en la lista las filas (buffer, batch, workers) para la tabla final. */
    private static void agregarFilasFinales(int buffer, Map<Integer, Map<Integer, List<Long>>> tiempos,
                                            List<FilaFinal> filas) {
        for (int lote : tiempos.keySet()) {
            for (int workers : CANTIDAD_WORKERS) {
                List<Long> t = tiempos.get(lote).get(workers);
                filas.add(new FilaFinal(buffer, lote, workers,
                        mediana(t) / 1e6, media(t) / 1e6, desvio(t) / 1e6));
            }
        }
    }

    /** Imprime la tabla final con todos los datos, separada por grupos de buffer. */
    private static void imprimirTablaFinal(List<FilaFinal> filas) {
        System.out.println();
        System.out.println(color(NEGRITA, "=== TABLA FINAL (mediana de " + REPETICIONES + " repeticiones) ==="));
        System.out.println(String.format(Locale.ROOT, "%-8s %-7s %-9s %16s %12s %12s",
                "buffer", "batch", "workers", "tiempo (ms)", "media (ms)", "desvío (ms)"));
        System.out.println("-----------------------------------------------------------------------");
        Integer bufferAnterior = null;
        for (FilaFinal f : filas) {
            if (bufferAnterior != null && bufferAnterior != f.buffer) {
                System.out.println("-----------------------------------------------------------------------");
            }
            bufferAnterior = f.buffer;
            System.out.println(
                    color(MAGENTA, String.format(Locale.ROOT, "%-8d", f.buffer)) + " "
                            + color(AMARILLO, String.format(Locale.ROOT, "%-7d", f.batch)) + " "
                            + color(CIAN, String.format(Locale.ROOT, "%-9d", f.workers)) + " "
                            + color(VERDE, String.format(Locale.ROOT, "%16.2f", f.medianaMs))
                            + String.format(Locale.ROOT, " %12.2f %12.2f", f.mediaMs, f.desvioMs));
        }
    }

    /** Devuelve la fila del resumen final con la mejor combinación (workers > 1) de ese buffer. */
    private static String mejorSpeedup(int buffer, Map<Integer, Map<Integer, List<Long>>> tiempos) {
        double mejor = Double.NEGATIVE_INFINITY;
        int mejorLote = 0;
        int mejorWorkers = 0;
        for (int lote : tiempos.keySet()) {
            for (int workers : CANTIDAD_WORKERS) {
                if (workers == 1) {
                    continue;
                }
                double speedup = mediana(tiempos.get(lote).get(1)) / mediana(tiempos.get(lote).get(workers));
                if (speedup > mejor) {
                    mejor = speedup;
                    mejorLote = lote;
                    mejorWorkers = workers;
                }
            }
        }
        return String.format(Locale.ROOT, "%-8d %9.2fx %9d %7d", buffer, mejor, mejorWorkers, mejorLote);
    }

    /** Aplica un color ANSI al texto (si los colores están activados). */
    private static String color(String codigo, String texto) {
        return COLORES ? codigo + texto + RESET : texto;
    }

    /** Mediana de una lista de tiempos. */
    private static double mediana(List<Long> valores) {
        List<Long> orden = new ArrayList<>(valores);
        Collections.sort(orden);
        int n = orden.size();
        return n % 2 == 1 ? orden.get(n / 2) : (orden.get(n / 2 - 1) + orden.get(n / 2)) / 2.0;
    }

    /** Media de una lista de tiempos. */
    private static double media(List<Long> valores) {
        return valores.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    /** Desvío estándar muestral de una lista de tiempos. */
    private static double desvio(List<Long> valores) {
        if (valores.size() < 2) {
            return 0;
        }
        double media = media(valores);
        double suma = 0;
        for (long v : valores) {
            suma += (v - media) * (v - media);
        }
        return Math.sqrt(suma / (valores.size() - 1));
    }
}