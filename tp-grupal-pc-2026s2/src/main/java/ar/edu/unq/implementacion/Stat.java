package ar.edu.unq.implementacion;

//Acá se guardan estadísticas relativas a UN solo archivo tras su procesamiento.
public class Stat {
    private CardType cardType;
    private int cantidadDeIei;
    private double sumaDeIei;
    private double sumaDeCuadradosDeIei;

    public Stat(int cantidadDeIei, double sumaDeIei, double sumaDeCuadradosDeIei, CardType cardType) {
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

    public double getSumaDeIei() {
        return this.sumaDeIei;
    }

    public double getSumaDeCuadradosDeIei() {
        return this.sumaDeCuadradosDeIei;
    }

}
