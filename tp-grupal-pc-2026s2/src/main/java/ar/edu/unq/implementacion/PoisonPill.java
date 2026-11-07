package ar.edu.unq.implementacion;

//Es una tarea cuya única intención es matar al Worker que la ejecuta.
public class PoisonPill extends Task {
    @Override
    public void run() {
        throw new PoisonException();
    }
}
