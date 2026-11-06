package ar.edu.unq.implementacion;

//Es un monitor. Su función es que el Main se quede bloqueado esperando acá hasta que todos los StatsWorkers se declaren como inactivos.
public class WorkerCounter {
    private int cantWorkersActivos;

    public WorkerCounter(int cantWorkers) {
        this.cantWorkersActivos = cantWorkers;
    }

    public synchronized void esperar() {
        while(!puedeRealizarEstadistica()) {
            try {
                wait();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        //termina su espera y puede continuar su ejecución por fuera de este method.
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
