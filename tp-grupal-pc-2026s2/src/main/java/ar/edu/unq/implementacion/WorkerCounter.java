package ar.edu.unq.implementacion;

//Es un monitor
public class WorkerCounter {
    private int cantWorkersActivos;

    public WorkerCounter(int cantWorkers) {
        this.cantWorkersActivos = cantWorkers;
    }

    public synchronized void realizarEstadisticaFinal() {
        while(!puedeRealizarEstadistica()) {
            try {
                wait();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        //realización de la estadística final
        //recordar lo del timer ya iniciado en Main
    }

    //lo que haría un Worker tras tomarse una PoisonPill
    public synchronized void declaraseInactivo() {
        cantWorkersActivos--;
        if(cantWorkersActivos == 0) {
            notify(); //pues vamos a tener a un único thread esperando a que no haya más workers activos.
        }
    }

    private boolean puedeRealizarEstadistica() {
        return cantWorkersActivos == 0;
    }
}
