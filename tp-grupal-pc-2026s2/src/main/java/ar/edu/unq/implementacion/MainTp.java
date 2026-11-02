package ar.edu.unq.implementacion;

public class MainTp {
    // En Main se debe inicializar todos los elementos
    // Tanto Main como StatsTask, la haremos en conjunto de forma cooperativa.

    // - Armar lotes desde los archivos.csv

    // Dudas resueltas:

    //1) ¿Un lote es UN archivo?
    //Un lote esta compuesto por varios archivos

    // 2) Main debe crear una StatsTask de cada lote?
    // Flujo de archivos (En main)
    // Archivos -> Lote -> StasTask

    //3) Crear una estructura para guardar las estadisticas (posible monitor)

    // 4) - Crear Buffer (es un monitor):
    // Tendra una variable de tamaño N
    // (Usar de guia el ejercicio 8 de monitores)

    // - Crear ThreadPool (ejercicio 11)
    //ThreadPool threadPool = new ThreadPool(Buffer buffer, int cantWorkers);

    //- En ThreadPool, crear (cantWorkers) threads

    // Los threads conocen al Buffer y consumen las tareas de él.

    // Iniciar timer al principio y pararlo al final.

    // 5) crear todas las StatsTask en base a los Lotes generados

    //6) Hacer launch de todas las StatsTasks creadas en el ThreadPool

    //7) Hacer threadPool.stop(); (manda n PoisonPills para matar a todos los workers, siendo n la cantidad de workers recibida por parámetro en el programa)

    //8) Hacer workerCounter.realizarEstadisticaFinal(), el cual le va a permitir al Main realizar la estadística final cuando todos los workers
    //se haya declarado inactivos. Mientras no sea así, se queda en espera.
}
