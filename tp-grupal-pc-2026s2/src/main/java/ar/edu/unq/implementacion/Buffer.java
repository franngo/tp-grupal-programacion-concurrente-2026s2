package ar.edu.unq.implementacion;

//Es un monitor
public class Buffer {
    Task[] buffer;
    private int primeraParaConsumir = 0;
    private int proximaLibre = 0;

    //Con n+1 slots para que, si solo queda libre el slot extra, eso significa que toddo el buffer está ocupado
    public Buffer(int bufferSize) {
        this.buffer = new Task[bufferSize+1];
    }

    public synchronized Task consumir() {
        while(!puedeConsumir()) {
            try {
                wait();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        Task aDevolver = buffer[primeraParaConsumir];
        primeraParaConsumir = next(primeraParaConsumir);
        notify();
        return aDevolver;
    }

    public synchronized void producir(Task dato) {
        while(!puedeProducir()) {
            try {
                wait();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        buffer[proximaLibre] = dato;
        proximaLibre = next(proximaLibre);
        notify();
    }

    private boolean puedeConsumir() {
        return primeraParaConsumir != proximaLibre;
    }

    //si solo queda libre la posición extra del arrat, entonces significa que toddo el buffer está ocupado
    private boolean puedeProducir() {
        return next(proximaLibre) != primeraParaConsumir;
    }

    private int next(int indice) {
        return (1 + indice) % buffer.length;
    }
}
