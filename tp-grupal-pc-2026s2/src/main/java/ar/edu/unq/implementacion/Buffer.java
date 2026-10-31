package concurrente;

public class Buffer {
    Object[] buffer;

    public Buffer(int dimension) {
        this.buffer = new Object[dimension+1];
    }

    public synchronized void produce(Object obj) {
        // Si hay espacio disponible lo agrega, sino a dormir.
    }

    public synchronized Object consume(Object obj) {
        // Si hay para consumir, lo consume, sino a dormir
        return null;
    }
}
