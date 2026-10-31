package concurrente;

public class ThreadPool {
    Buffer buffer;
    public ThreadPool(Buffer buffer,int cantWorkers) {
        this.buffer = buffer;
        createWorkers(cantWorkers);

    }

    private void createWorkers(int cantWorkers) {
        // Bucle de inicializacion de workers
        for (int i = 0; i < cantWorkers; i++) {
            new StatsWorker(buffer); // Cada worker conoce al buffer
            // Muy importante: Inicializar con start() cada thread
        }
    }

    public synchronized void launch(Task task) {
        buffer.produce(task);
    }
}
