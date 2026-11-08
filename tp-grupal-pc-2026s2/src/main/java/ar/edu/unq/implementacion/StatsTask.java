package ar.edu.unq.implementacion;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//Calcula una Stat para cada File del Batch asociado, para la cual calcula cantidad de IEI, suma de los IEI, y suma de los cuadrados de los IEI.
//Al tener todas esas stats, las guarda en un MonitorStatMap, que es una estructura de almacenamiento.
public class StatsTask extends Task {
    Batch batch;
    MonitorStatMap monitorStats;

    public StatsTask(Batch batch, MonitorStatMap monitorStatMap) {
        this.batch = batch;
        this.monitorStats = monitorStatMap;
    }

    @Override
    public void run() {
        //Procesamos el lote y guardamos cada Stat obtenida en un map local en donde corresponde.

        Map<CardType, List<Stat>> statsMap = this.estructuraDatosIntermedia();

        for (File file : batch.files()) {
            Stat statDeFile = this.procesarArchivo(file);

            //Guardamos la Stat en donde corresponde en el map local.
            statsMap.get(statDeFile.getCardType()).add(statDeFile);
        }

        //Ahora, ya con el map local con toda la información, movemos esas stats a la estructura de almacenamiento global (monitor).
        this.monitorStats.addStats(statsMap);

    }

    public Stat procesarArchivo(File archivo) {
        //Acá hacemos un "try-with-resources", que sirve para crear recursos que tienen que ser cerrados al finalizar el bloque
        try (BufferedReader br = new BufferedReader(new FileReader(archivo))) {
            CardType card = CardType.toCardType((archivo.getName()));

            String linea;
            //Descartamos el encabezado
            String encabezado = br.readLine();

            //Si bien se nos dice que los archivos procesados van a tener el encabezado y al menos 2 eventos, igual manejamos el caso en que no hay eventos.
            //Si la primera línea post encabezado es vacía, significa que el archivo no tiene ningún evento, por lo que no hay nada por procesar
            String primeraLineaDatos = br.readLine();
            if (primeraLineaDatos == null) return new Stat(0, 0L, 0L,card); // Como el 0 es el neutro de la suma, no va a afectar en los cálculos globales

            //Acá vamos a guardar el timestamp "anterior" para el cálculo del IEI
            long timestampLineaAnterior = this.extraerTimestamp(primeraLineaDatos);

            //en estas variables es donde vamos a acumular los datos tras ek procesamiento de los IEI.
            int cantidadDeIei = 0;
            double sumaDeIei = 0;
            double sumaDeCuadradosDeIei = 0;

            //acá vamos a guardar el timestamp "actual" para el cálculo del IEI
            long timestampLineaActual;

            long iei;

            //Ahora procesamos el resto de las líneas del archivos para calcular los IEI y los datos requeridos.
            while ((linea = br.readLine()) != null) {

                //acá vamos a guardar el timestamp "actual" para el cálculo del IEI
                timestampLineaActual = extraerTimestamp(linea);

                iei = timestampLineaActual - timestampLineaAnterior;

                //Acumular los datos (suma, cantidad, suma de cuadrados)
                cantidadDeIei++;
                sumaDeIei += iei;
                sumaDeCuadradosDeIei += (iei * iei);

                timestampLineaAnterior = timestampLineaActual;
            }

            return new Stat(cantidadDeIei, sumaDeIei, sumaDeCuadradosDeIei, card);

        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Error al leer el archivo.");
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

    private long extraerTimestamp(String lineaDatos) {
        //Los eventos se registran en el formato (timestamp, x, y, polarity) separados por comas (originalmente una fila de un .csv con múltiples columnas, pero se traduce a un String con ese formato).
        String[] partes = lineaDatos.split(",");
        return Long.parseLong(partes[0]);
    }
}

