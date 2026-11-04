package ar.edu.unq.implementacion;

public class StatsWorker extends Thread {
    Buffer buffer;
    PartialStatsMap partialStatsMap;

    public StatsWorker(Buffer buffer, PartialStatsMap partialStatsMap) {
        buffer = buffer;
        partialStatsMap = partialStatsMap;
    }

    @Override
    public void run() {
        Task task;
        while (true) {
            task = buffer.consume();
            task.run();
        }
    }
}
