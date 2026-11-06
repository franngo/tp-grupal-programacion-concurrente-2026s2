package ar.edu.unq.implementacion;

import ar.edu.unq.implementacion.PoisonPill;

import java.util.List;

public class ThreadPool {
    Buffer buffer;
    MonitorStatMap monitorStatMap;
    WorkerCounter workerCounter;
    int cantWorkers; //la cantidad de threads Workers que se inicializan para atender las tareas que se envian.

    public ThreadPool(Buffer buffer, int cantWorkers, MonitorStatMap monitorStatMap, WorkerCounter workerCounter) {
        this.buffer = buffer;
        this.monitorStatMap = monitorStatMap;
        this.workerCounter = workerCounter;
        this.cantWorkers = cantWorkers;

        createWorkers(cantWorkers);
    }

    private void createWorkers(int cantWorkers) {
        for (int i = 0; i < cantWorkers; i++) {
            new StatsWorker(buffer, workerCounter)
                    .start();
        }
    }

    public synchronized void launch(Task task) {
        buffer.produce(task);
    }

    /*
    Acá llevamos a cabo un Poison Pill Pattern.
    Producimos cantWorkers veces la tarea PoisonPill, de modo que los cantWorkers workers la tomen, la ejecuten y finalicen su ejecución.
    No se va a poder dar que uno la tome dos veces, porque, al tomar una de estas, el Worker finaliza su ejecución y ya no toma más tareas.
    Por tanto, las cantWorkers PoisonPills van a alcanzar para matar a todos los Workers que fueron iniciados.
    De esta forma, terminamos el ciclo de vida de los Workers de forma controlada y no de forma abrupta.
     */
    public synchronized void stop() {
        for(int i=0; i<this.cantWorkers; i++) {
            buffer.produce(new PoisonPill());
        }
    }
}
