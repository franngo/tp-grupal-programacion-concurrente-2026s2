package ar.edu.unq.implementacion;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Batch {
    List<File> batch = new ArrayList<>();

    // Cantidad de archivos por tipo de carta
    Map<CardType, Integer> filesPerType= new HashMap<>();

    public void addToBatch(File file) {
        batch.add(file);
    }
}
