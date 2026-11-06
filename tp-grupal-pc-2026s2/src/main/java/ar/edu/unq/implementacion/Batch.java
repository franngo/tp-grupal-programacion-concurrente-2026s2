package ar.edu.unq.implementacion;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//Representa un lote de archivos a procesar
public class Batch {
    List<File> files = new ArrayList<>();

    // Cantidad de archivos por tipo de carta
    Map<CardType, Integer> filesPerType= new HashMap<>(); //¿realmente necesitamos tener esto? Pensar.

    public void addToBatch(File file) {
        files.add(file);
    }

    public List<File> files() {
        return this.files;
    }
}
