package ar.edu.unq.implementacion;

//Es el thread que se encarga de consumir las tareas que un ThreadPool carga en un Buffer y de ejecutarlas.
public class StatsWorker extends Thread {
    Buffer buffer;
    WorkerCounter workerCounter;

    public StatsWorker(Buffer buffer, WorkerCounter workerCounter) {
        this.buffer = buffer;
        this.workerCounter = workerCounter;
    }

    @Override
    public void run() {
        try {
            Task task;
            while(true) {
                task = buffer.consume();
                task.run(); //Se lleva a cabo la tarea.
            }
        } catch(PoisonException e) {
            workerCounter.declaraseInactivo();
        }

//        while (true) {
//            task = buffer.consume();
//            try {
//                task.run();
//            } catch (PoisonException e) {
//                workerCounter.declaraseInactivo();
//            }
//        }
    }
}
