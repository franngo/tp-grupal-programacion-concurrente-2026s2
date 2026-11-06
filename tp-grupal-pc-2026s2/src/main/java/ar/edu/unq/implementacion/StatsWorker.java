package ar.edu.unq.implementacion;

import ar.edu.unq.ejercicio_11.Worker;

public class StatsWorker extends Thread {
    Buffer buffer;
    WorkerCounter workerCounter;

    public StatsWorker(Buffer buffer, WorkerCounter workerCounter) {
        this.buffer = buffer;
        this.workerCounter = workerCounter;
    }

    @Override
    public void run() {
        Task task;
        while (true) {
            task = buffer.consume();
            try {
                task.run();
            } catch (PoisonException e) {
                workerCounter.declaraseInactivo();
            }
        }
    }
}
