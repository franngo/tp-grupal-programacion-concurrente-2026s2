package ar.edu.unq.implementacion;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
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
 *   frecuencia de la CPU, caché de archivos del SO). Repitiendo se puede
 *   promediar y medir el desvío para saber cuánto confiar en el número.
 * - Los errores de concurrencia (carreras, deadlocks) no son determinísticos:
 *   pueden aparecer solo en algunas ejecuciones. TODAS las repeticiones se
 *   verifican contra la referencia (también las descartadas).
 *
 * CÓMO SE MIDE Y SE PROCESAN LOS DATOS (esto va documentado en el informe)
 * ------------------------------------------------------------------------
 * - Todas las ejecuciones corren dentro de la MISMA JVM (la del test), como
 *   pide el enunciado: así el warm-up de la JVM (carga de clases, JIT) se nota
 *   en las primeras corridas, que son justamente las que se descartan. El
 *   tiempo medido es el de Main.main(...). Se supone que Main no depende de
 *   estado estático entre llamadas y no llama a System.exit.
 * - Cada combinación (buffer, lote, workers) se ejecuta REPETICIONES veces.
 * - Se DESCARTAN las primeras DESCARTADAS corridas de cada combinación
 *   (calentamiento: caché de archivos del SO, frecuencia de la CPU, etc.) y
 *   se PROMEDIAN las restantes. Con esas mismas corridas se calcula también el
 *   desvío estándar muestral (n-1) y, como dato extra, la mediana.
 * - Speedup = media con 1 worker / media con N workers (mismo buffer y lote).
 * - En cada repetición las combinaciones se recorren en orden aleatorio, para
 *   que la deriva de la máquina (temperatura, otros procesos) afecte a todas
 *   por igual.
 * - TODAS las pruebas deben correrse en el mismo equipo. El test imprime y
 *   guarda los datos del hardware (micro, memoria, SO) para el informe.
 *
 * QUÉ GENERA (carpeta target/evaluacion)
 * --------------------------------------
 * - entorno.txt         : hardware, SO, Java y parámetros de la medición.
 * - tiempos_crudos.csv  : cada corrida individual (marcando las descartadas).
 * - resumen.csv         : media, mediana, desvío y speedup por combinación.
 * Por consola solo se muestra el entorno y el avance de las repeticiones.
 */
class MainConcurrenciaLoteExtensoTest {

    private static final Path ORIGEN =
            Paths.get("src/test/java/ar/edu/unq/implementacion/poker_csv_large");

    private static final Path SALIDA = Paths.get("target", "evaluacion");

    private static final int TIMEOUT_SEGUNDOS = 30;

    private static final int[] TAMANOS_BUFFER = {2, 4, 6, 8, 10, 12};
    private static final int[] TAMANOS_LOTE = {1, 16, 32, 64, 130};
    private static final int[] CANTIDAD_WORKERS = {1, 4, 8, 16};

    /** Corridas totales por combinación (incluye las descartadas). */
    private static final int REPETICIONES = 30;
    /** Primeras corridas de cada combinación que se descartan (calentamiento). */
    private static final int DESCARTADAS = 10;

    // Colores ANSI de la consola (se desactivan si existe la variable NO_COLOR)
    private static final boolean COLORES = System.getenv("NO_COLOR") == null;
    private static final String RESET = "\u001B[0m";
    private static final String NEGRITA = "\u001B[1m";
    private static final String MAGENTA = "\u001B[35m"; // buffer
    private static final String GRIS = "\u001B[90m";    // corridas descartadas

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
        final double mediaMs;
        final double medianaMs;
        final double desvioMs;
        final double speedup;

        FilaFinal(int buffer, int batch, int workers, double mediaMs, double medianaMs,
                  double desvioMs, double speedup) {
            this.buffer = buffer;
            this.batch = batch;
            this.workers = workers;
            this.mediaMs = mediaMs;
            this.medianaMs = medianaMs;
            this.desvioMs = desvioMs;
            this.speedup = speedup;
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
     * Corre Main.main en esta misma JVM (en un hilo aparte, con timeout) y devuelve las
     * filas de resultados.csv y el tiempo que tardó. La salida del Main se captura y
     * solo se muestra si falla.
     */
    private Resultado ejecutar(int buffer, int workers, int batch) throws IOException, InterruptedException {
        Path csv = tmp.resolve("resultados").resolve("resultados.csv");
        Files.deleteIfExists(csv);

        String[] args = {carpetaDatos.toString(), String.valueOf(buffer),
                String.valueOf(workers), String.valueOf(batch)};

        PrintStream outOriginal = System.out;
        PrintStream errOriginal = System.err;
        ByteArrayOutputStream capturada = new ByteArrayOutputStream();
        PrintStream silencio = new PrintStream(capturada, true, "UTF-8");
        ExecutorService ejecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "main-bajo-prueba");
            t.setDaemon(true);
            return t;
        });

        long nanos;
        System.setOut(silencio);
        System.setErr(silencio);
        try {
            Future<Long> futuro = ejecutor.submit(() -> {
                long inicio = System.nanoTime();
                Main.main(args);
                return System.nanoTime() - inicio;
            });
            try {
                nanos = futuro.get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                futuro.cancel(true);
                fail("Se colgó con buffer=" + buffer + " workers=" + workers + " batch=" + batch);
                return null;
            } catch (ExecutionException e) {
                fail("El Main terminó con error:\n" + e.getCause() + "\n" + capturada.toString("UTF-8"),
                        e.getCause());
                return null;
            }
        } finally {
            System.setOut(outOriginal);
            System.setErr(errOriginal);
            ejecutor.shutdownNow();
        }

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
        assertTrue(REPETICIONES > DESCARTADAS, "Hay que dejar al menos una corrida para promediar");

        List<String> entorno = describirEntorno();
        System.out.println(color(NEGRITA, "=== Entorno de medición ==="));
        entorno.forEach(System.out::println);
        Files.createDirectories(SALIDA);
        Files.write(SALIDA.resolve("entorno.txt"), entorno, StandardCharsets.UTF_8);

        List<FilaFinal> filasFinales = new ArrayList<>();
        // Todas las corridas: buffer -> lote -> workers -> tiempos en orden de ejecución
        Map<Integer, Map<Integer, Map<Integer, List<Long>>>> todos = new TreeMap<>();

        for (int buffer : TAMANOS_BUFFER) {
            System.out.println();
            System.out.println(color(NEGRITA + MAGENTA, "##########################################################"));
            System.out.println(color(NEGRITA + MAGENTA, "#  CAMBIO DE BUFFER: las siguientes pruebas usan buffer=" + buffer));
            System.out.println(color(NEGRITA + MAGENTA, "##########################################################"));

            Map<Integer, Map<Integer, List<Long>>> tiempos = medirBuffer(buffer);
            todos.put(buffer, tiempos);
            agregarFilasFinales(buffer, tiempos, filasFinales);
        }

        escribirCrudos(SALIDA.resolve("tiempos_crudos.csv"), todos);
        escribirResumen(SALIDA.resolve("resumen.csv"), filasFinales);
        System.out.println();
        System.out.println("Listo. Datos para el informe (crudos y resumen) en: " + SALIDA.toAbsolutePath());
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

        // tiempos.get(lote).get(workers) = tiempos de cada repetición (en orden)
        Map<Integer, Map<Integer, List<Long>>> tiempos = new TreeMap<>();
        for (int[] c : combinaciones) {
            tiempos.computeIfAbsent(c[0], k -> new TreeMap<>()).put(c[1], new ArrayList<>());
        }

        // En cada repetición se recorren todas las combinaciones en orden aleatorio
        Random azar = new Random(42 + buffer);
        for (int rep = 1; rep <= REPETICIONES; rep++) {
            boolean descartada = rep <= DESCARTADAS;
            List<int[]> orden = new ArrayList<>(combinaciones);
            Collections.shuffle(orden, azar);
            for (int[] c : orden) {
                int lote = c[0];
                int workers = c[1];
                Resultado r = ejecutar(buffer, workers, lote);
                compararConReferencia(referencia, r.filas, buffer, workers, lote);
                tiempos.get(lote).get(workers).add(r.nanos);
            }
            System.out.println(String.format(Locale.ROOT, "buffer=%s: repetición %d/%d completada%s",
                    color(MAGENTA, String.valueOf(buffer)), rep, REPETICIONES,
                    descartada ? color(GRIS, " (descartada: calentamiento)") : ""));
        }
        return tiempos;
    }

    /** Corridas que entran en las estadísticas: se descartan las primeras DESCARTADAS. */
    private static List<Long> validos(List<Long> todos) {
        return todos.subList(Math.min(DESCARTADAS, todos.size()), todos.size());
    }

    /** Guarda en la lista las filas (buffer, batch, workers) para la tabla final. */
    private static void agregarFilasFinales(int buffer, Map<Integer, Map<Integer, List<Long>>> tiempos,
                                            List<FilaFinal> filas) {
        for (int lote : tiempos.keySet()) {
            double mediaSecuencial = media(validos(tiempos.get(lote).get(1)));
            for (int workers : CANTIDAD_WORKERS) {
                List<Long> t = validos(tiempos.get(lote).get(workers));
                double media = media(t);
                filas.add(new FilaFinal(buffer, lote, workers,
                        media / 1e6, mediana(t) / 1e6, desvio(t) / 1e6, mediaSecuencial / media));
            }
        }
    }

    // ------------------------------------------------------------------
    // Archivos de salida para el informe
    // ------------------------------------------------------------------

    /** Todas las corridas individuales, marcando cuáles se descartaron. */
    private static void escribirCrudos(Path destino,
                                       Map<Integer, Map<Integer, Map<Integer, List<Long>>>> todos) throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add("buffer,batch,workers,repeticion,descartada,tiempo_ms");
        for (Map.Entry<Integer, Map<Integer, Map<Integer, List<Long>>>> b : todos.entrySet()) {
            for (Map.Entry<Integer, Map<Integer, List<Long>>> l : b.getValue().entrySet()) {
                for (Map.Entry<Integer, List<Long>> w : l.getValue().entrySet()) {
                    List<Long> t = w.getValue();
                    for (int i = 0; i < t.size(); i++) {
                        lineas.add(String.format(Locale.ROOT, "%d,%d,%d,%d,%s,%.3f",
                                b.getKey(), l.getKey(), w.getKey(), i + 1, i < DESCARTADAS, t.get(i) / 1e6));
                    }
                }
            }
        }
        Files.write(destino, lineas, StandardCharsets.UTF_8);
    }

    /** Una fila por combinación con las estadísticas ya procesadas. */
    private static void escribirResumen(Path destino, List<FilaFinal> filas) throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add("buffer,batch,workers,corridas_usadas,media_ms,mediana_ms,desvio_ms,speedup");
        for (FilaFinal f : filas) {
            lineas.add(String.format(Locale.ROOT, "%d,%d,%d,%d,%.3f,%.3f,%.3f,%.3f",
                    f.buffer, f.batch, f.workers, REPETICIONES - DESCARTADAS,
                    f.mediaMs, f.medianaMs, f.desvioMs, f.speedup));
        }
        Files.write(destino, lineas, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------
    // Datos del entorno (hardware, SO, Java)
    // ------------------------------------------------------------------

    @SuppressWarnings("deprecation")
    private static List<String> describirEntorno() {
        List<String> l = new ArrayList<>();
        l.add("Microprocesador: " + modeloCpu());
        l.add("Núcleos lógicos disponibles para la JVM: " + Runtime.getRuntime().availableProcessors());
        try {
            java.lang.management.OperatingSystemMXBean bean = ManagementFactory.getOperatingSystemMXBean();
            if (bean instanceof com.sun.management.OperatingSystemMXBean) {
                com.sun.management.OperatingSystemMXBean ext = (com.sun.management.OperatingSystemMXBean) bean;
                l.add(String.format(Locale.ROOT, "Memoria RAM total: %.2f GiB",
                        ext.getTotalPhysicalMemorySize() / (1024.0 * 1024 * 1024)));
                l.add(String.format(Locale.ROOT, "Memoria RAM libre al iniciar el test: %.2f GiB",
                        ext.getFreePhysicalMemorySize() / (1024.0 * 1024 * 1024)));
            }
        } catch (Throwable e) {
            l.add("Memoria RAM: no se pudo obtener");
        }
        l.add("Sistema operativo: " + descripcionSO());
        l.add("Arquitectura: " + System.getProperty("os.arch"));
        l.add("Java: " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + ")");
        l.add("Todas las corridas se ejecutan en la misma JVM (el warm-up queda en las corridas descartadas)");
        l.add("Heap máximo por defecto de la JVM: " + Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MiB");
        l.add("Buffers probados: " + Arrays.toString(TAMANOS_BUFFER));
        l.add("Tamaños de lote probados: " + Arrays.toString(TAMANOS_LOTE));
        l.add("Cantidades de workers probadas: " + Arrays.toString(CANTIDAD_WORKERS));
        l.add("Corridas por combinación: " + REPETICIONES + " (se descartan las primeras " + DESCARTADAS
                + "; se promedian las " + (REPETICIONES - DESCARTADAS) + " restantes)");
        return l;
    }

    private static String descripcionSO() {
        String base = System.getProperty("os.name") + " " + System.getProperty("os.version");
        try {
            Path osRelease = Paths.get("/etc/os-release");
            if (Files.exists(osRelease)) {
                for (String linea : Files.readAllLines(osRelease)) {
                    if (linea.startsWith("PRETTY_NAME=")) {
                        String nombre = linea.substring("PRETTY_NAME=".length()).replace("\"", "");
                        return nombre + " (kernel " + System.getProperty("os.version") + ")";
                    }
                }
            }
        } catch (IOException e) {
            // se usa el valor base
        }
        return base;
    }

    private static String modeloCpu() {
        String so = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (so.contains("linux")) {
                for (String linea : Files.readAllLines(Paths.get("/proc/cpuinfo"))) {
                    if (linea.startsWith("model name") || linea.startsWith("Model name")) {
                        return linea.substring(linea.indexOf(':') + 1).trim();
                    }
                }
            } else if (so.contains("mac")) {
                String r = ejecutarComando("sysctl", "-n", "machdep.cpu.brand_string");
                if (!r.isEmpty()) {
                    return r;
                }
            } else if (so.contains("win")) {
                String env = System.getenv("PROCESSOR_IDENTIFIER");
                if (env != null && !env.isEmpty()) {
                    return env;
                }
            }
        } catch (Exception e) {
            // se usa el valor por defecto
        }
        return "no se pudo detectar (completar a mano) - arquitectura " + System.getProperty("os.arch");
    }

    private static String ejecutarComando(String... comando) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(comando).redirectErrorStream(true).start();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String linea = br.readLine();
            p.waitFor(5, TimeUnit.SECONDS);
            return linea == null ? "" : linea.trim();
        }
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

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