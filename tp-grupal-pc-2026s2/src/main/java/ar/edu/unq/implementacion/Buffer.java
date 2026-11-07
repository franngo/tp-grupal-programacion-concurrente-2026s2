package ar.edu.unq.implementacion;

//Es un monitor. Se utiliza para llevar a cabo una producción-consumo de tareas
public class Buffer {
    Task[] buffer;
    private int primeraParaConsumir = 0;
    private int proximaLibre = 0;

    //Con n+1 posiciones para que, si solo queda libre la posición extra, eso significa que el buffer está lleno (todos sus slots reales están ocupados)
    public Buffer(int bufferSize) {
        this.buffer = new Task[bufferSize+1];
    }

    public synchronized Task consume() {
        while(!puedeConsumir()) {
            try {
                wait();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        Task aDevolver = buffer[primeraParaConsumir];
        primeraParaConsumir = next(primeraParaConsumir);
        notifyAll();
        return aDevolver;
    }

    public synchronized void produce(Task dato) {
        while(!puedeProducir()) {
            try {
                wait();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        buffer[proximaLibre] = dato;
        proximaLibre = next(proximaLibre);
        notifyAll();
    }

    private boolean puedeConsumir() {
        return primeraParaConsumir != proximaLibre;
    }

    //si solo queda libre la posición extra del array, entonces significa que toddo el buffer está ocupado
    private boolean puedeProducir() {
        return next(proximaLibre) != primeraParaConsumir;
    }

    private int next(int indice) {
        return (1 + indice) % buffer.length;
    }
}
