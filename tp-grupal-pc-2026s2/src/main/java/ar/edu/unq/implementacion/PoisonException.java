package ar.edu.unq.implementacion;

public class PoisonException extends RuntimeException {
  public PoisonException() {
    super("El thread actual ha sido dado de baja.");
  }
}
