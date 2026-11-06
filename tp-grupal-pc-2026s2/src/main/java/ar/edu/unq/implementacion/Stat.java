package ar.edu.unq.implementacion;

public class Stat {
    //Acá se guardan estadísticas relativas a UN solo archivo
    CardType cardType;
    int cantidadDeIei;
    long sumaDeIei;
    long sumaDeCuadradosDeIei;

    public Stat(int cantidadDeIei, long sumaDeIei, long sumaDeCuadradosDeIei, CardType cardType) {
        this.cardType = cardType;
        this.cantidadDeIei = cantidadDeIei;
        this.sumaDeIei = sumaDeIei;
        this.sumaDeCuadradosDeIei = sumaDeCuadradosDeIei;
    }

    public void increment(Stat stat) {
        this.sumaDeIei += stat.sumaDeIei;
        this.cantidadDeIei += stat.cantidadDeIei;
    }

    //y después harán falta getters

}
