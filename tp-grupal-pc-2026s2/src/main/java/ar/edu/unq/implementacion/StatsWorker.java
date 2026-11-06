package ar.edu.unq.implementacion;

public class StatsWorker extends Thread {
    Buffer buffer;

    public StatsWorker(Buffer buffer) {
        buffer = buffer;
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
