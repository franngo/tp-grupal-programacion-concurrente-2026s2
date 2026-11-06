package ar.edu.unq.implementacion;

import java.util.List;

public class ThreadPool {
    Buffer buffer;
    MonitorStatMap monitorStatMap;
    WorkerCounter workerCounter;

    public ThreadPool(Buffer buffer,int cantWorkers, MonitorStatMap monitorStatMap, WorkerCounter workerCounter) {
        this.buffer = buffer;
        this.monitorStatMap = monitorStatMap;
        this.workerCounter = workerCounter;
        createWorkers(cantWorkers);

    }

    private void createWorkers(int cantWorkers) {
        for (int i = 0; i < cantWorkers; i++) {
            new StatsWorker(buffer, workerCounter)
                    .start();
        }
    }

    public synchronized void launch(List<Batch> batches) {
        for (Batch batch : batches) {
            buffer.produce(new StatsTask(batch, this.monitorStatMap));
        }
    }
}
