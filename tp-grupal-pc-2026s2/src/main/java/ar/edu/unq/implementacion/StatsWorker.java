package concurrente;

public class StatsWorker extends Thread {
    Buffer buffer;
    public StatsWorker(Buffer buffer) {
        buffer = buffer;
    }

    @Override
    public void run() {
        while (true) { // Vuelve a consumir una y otra vez..
            // Consume del buffer
            // Ejecuta el run de la tarea (Task)

        }
    }
}
