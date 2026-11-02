package ar.edu.unq.implementacion;

public class ThreadPool {
    Buffer buffer;
    PartialStatsMap partialStatsMap;

    public ThreadPool(Buffer buffer,int cantWorkers, PartialStatsMap partialStatsMap) {
        this.buffer = buffer;
        this.partialStatsMap = partialStatsMap;
        createWorkers(cantWorkers);

    }

    private void createWorkers(int cantWorkers) {
        for (int i = 0; i < cantWorkers; i++) {
            new StatsWorker(buffer, partialStatsMap)
                    .start();
        }
    }

    public synchronized void launch(Task task) {
        buffer.produce(task);
    }
}
