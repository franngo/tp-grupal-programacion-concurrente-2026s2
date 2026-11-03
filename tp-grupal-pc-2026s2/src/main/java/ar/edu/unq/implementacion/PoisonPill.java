package ar.edu.unq.implementacion;

public class PoisonPill extends Task {
    @Override
    public void run() {
        throw new PoisonException();
    }
}
