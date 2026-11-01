package ar.edu.unq.implementacion;

public class Buffer {
    Task[] buffer;

    public Buffer(int dimension) {
        this.buffer = new Task[dimension+1];
    }

    public synchronized void produce(Task obj) {
        // Si hay espacio disponible lo agrega, sino a dormir.
    }

    public synchronized Task consume() {
        // Si hay para consumir, lo consume, sino a dormir
        return null;
    }
}
