package ar.edu.unq.implementacion;

//Acá se guardan estadísticas relativas a UN solo archivo tras su procesamiento.
public class Stat {
    private CardType cardType;
    private int cantidadDeIei;
    private long sumaDeIei;
    private long sumaDeCuadradosDeIei;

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

    public CardType getCardType() {
        return this.cardType;
    }

    public int getCantidadDeIei() {
        return this.cantidadDeIei;
    }

    public long getSumaDeIei() {
        return this.sumaDeIei;
    }

    public long getSumaDeCuadradosDeIei() {
        return this.sumaDeCuadradosDeIei;
    }

}
