package ar.edu.unq.implementacion;

import java.util.List;

public class ThreadPool {
    Buffer buffer;

    public ThreadPool(Buffer buffer,int cantWorkers) {
        this.buffer = buffer;
        createWorkers(cantWorkers);

    }

    private void createWorkers(int cantWorkers) {
        for (int i = 0; i < cantWorkers; i++) {
            new StatsWorker(buffer)
                    .start();
        }
    }

    public synchronized void launch(List<Batch> batches) {
        for (Batch batch : batches) {
            buffer.produce(new StatsTask(batch));
        }
    }
}
