package ar.edu.unq.implementacion;

public class Stat {
    //Acá se guardan estadísticas relativas a UN solo archivo

    int cantidadDeIei;
    long sumaDeIei;
    long sumaDeCuadradosDeIei;

    public Stat(int cantidadDeIei, long sumaDeIei, long sumaDeCuadradosDeIei) {
        this.cantidadDeIei = cantidadDeIei;
        this.sumaDeIei = sumaDeIei;
        this.sumaDeCuadradosDeIei = sumaDeCuadradosDeIei;
    }

    //y después harán falta getters

}
