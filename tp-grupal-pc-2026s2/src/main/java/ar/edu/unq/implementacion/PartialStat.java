package ar.edu.unq.implementacion;

import java.util.HashMap;
import java.util.Map;

public class PartialStat {
    // Datos parciales de un lote
    // Un lote, puede tener diferentes archivos,
    // por eso se creo un map y un Stat para individualizar
    // los valores de cada tipo
    // (a chequear..)

    //Map<CardType, Stat> partialStats= new HashMap<>();

    public double getMedia_us(CardType cardType) {
        // Devuelve la media del tipo de carta dado
        return 0;
    }

    public double getStd_us(CardType cardType) {
        return 0;
    }

    public int getIntervals() {
        return 0;
    }

    public int getFiles(CardType cardType) {
        return  0;
    }
}
