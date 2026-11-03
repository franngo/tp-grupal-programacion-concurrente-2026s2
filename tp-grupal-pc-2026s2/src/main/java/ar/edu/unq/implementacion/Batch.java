package ar.edu.unq.implementacion;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Batch {
    List<File> batch = new ArrayList<>();

    public void addToBatch(File file) {
        batch.add(file);
    }
}
