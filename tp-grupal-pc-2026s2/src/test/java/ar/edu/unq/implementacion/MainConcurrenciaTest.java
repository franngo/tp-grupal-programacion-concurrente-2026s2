package ar.edu.unq.implementacion;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.stream.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MainConcurrenciaTest {

    private static final Path ORIGEN =
            Paths.get("src/main/java/ar/edu/unq/implementacion/poker_csv");

    @TempDir
    Path tmp;

    private Path carpetaDatos;

    // Copiamos los CSV a una carpeta temporal para no ensuciar el proyecto:
    // los resultados se escriben en la carpeta padre, o sea dentro de tmp.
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

    // Corre el Main y devuelve las filas del CSV indexadas por clase.
    private Map<String, String[]> ejecutar(int buffer, int workers, int batch) throws IOException {
        Path csv = tmp.resolve("resultados").resolve("resultados.csv");
        Files.deleteIfExists(csv);

        assertTimeoutPreemptively(Duration.ofSeconds(30), () ->
                        Main.main(new String[]{
                                carpetaDatos.toString(),
                                String.valueOf(buffer),
                                String.valueOf(workers),
                                String.valueOf(batch)
                        }),
                "Se colgó con buffer=" + buffer + " workers=" + workers + " batch=" + batch);

        assertTrue(Files.exists(csv), "No se generó resultados.csv");

        List<String> lineas = Files.readAllLines(csv);
        assertEquals("clase,archivos,intervalos,media_us,std_us", lineas.get(0));

        Map<String, String[]> filas = new TreeMap<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] campos = linea.split(",");
            filas.put(campos[0], campos);
        }
        return filas;
    }

    private static final int BUFFER = 8;          // capacidad fija del buffer
    private static final int REPETICIONES = 5;    // veces que se repite cada combinación
    private static final int[] TAMANOS_LOTE = {1, 16, 32, 64, 130};
    private static final int[] CANTIDAD_THREADS = {1, 4, 8, 16};

    // Producto cartesiano: 5 tamaños de lote x 4 cantidades de threads = 20 combinaciones,
    // x 5 repeticiones = 100 tests.
    static Stream<Arguments> combinaciones() {
        List<Arguments> casos = new ArrayList<>();
        for (int lote : TAMANOS_LOTE) {
            for (int threads : CANTIDAD_THREADS) {
                for (int rep = 0; rep < REPETICIONES; rep++) {
                    casos.add(Arguments.of(BUFFER, threads, lote));
                }
            }
        }
        return casos.stream();
    }

    @ParameterizedTest(name = "#{index}: buffer={0} workers={1} batch={2}")
    @MethodSource("combinaciones")
    void elResultadoConcurrenteCoincideConElSecuencial(int buffer, int workers, int batch)
            throws IOException {
        Map<String, String[]> esperado = ejecutar(8, 1, 1);
        Map<String, String[]> actual = ejecutar(buffer, workers, batch);

        assertEquals(esperado.keySet(), actual.keySet());
        for (String clase : esperado.keySet()) {
            // archivos e intervalos tienen que ser exactamente iguales
            assertEquals(esperado.get(clase)[1], actual.get(clase)[1], "archivos de " + clase);
            assertEquals(esperado.get(clase)[2], actual.get(clase)[2], "intervalos de " + clase);
            // media y desvío pueden variar en los últimos decimales (orden de suma)
            assertEquals(Double.parseDouble(esperado.get(clase)[3]),
                    Double.parseDouble(actual.get(clase)[3]), 1e-3, "media de " + clase);
            assertEquals(Double.parseDouble(esperado.get(clase)[4]),
                    Double.parseDouble(actual.get(clase)[4]), 1e-3, "desvío de " + clase);
        }
    }
}