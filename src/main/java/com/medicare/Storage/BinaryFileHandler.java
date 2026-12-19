package com.medicare.Storage;

import com.medicare.Exceptions.DataPersistenceException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BinaryFileHandler implements StorageHandler {

    @Override
    public String getFileExtension() {
        return ".dat";
    }

    @Override
    public <T extends Serializable> void save(String filePath, List<T> data) {
        if (data == null) {
            throw new IllegalArgumentException("Data list cannot be null");
        }
        saveAll(Map.of(filePath, data));
    }

    @Override
    public void saveAll(Map<String, List<? extends Serializable>> batch) {
        Map<Path, Path> staged = new LinkedHashMap<>();
        try {
            for (var e : batch.entrySet()) {
                Path target = Path.of(e.getKey());
                Path temp = target.resolveSibling(target.getFileName() + ".tmp");
                if (target.getParent() != null) {
                    Files.createDirectories(target.getParent());
                }
                staged.put(temp, target);
                try (var oos = new ObjectOutputStream(Files.newOutputStream(temp))) {
                    oos.writeObject(new ArrayList<>(e.getValue()));
                }
            }
            for (var e : staged.entrySet()) {
                Files.move(e.getKey(), e.getValue(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            for (Path temp : staged.keySet()) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
            throw new DataPersistenceException("Failed to save data", e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Serializable> List<T> load(String filePath) {
        Path target = Path.of(filePath);
        if (!Files.exists(target)) {
            return new ArrayList<>();
        }
        try (var ois = new ObjectInputStream(Files.newInputStream(target))) {
            if (ois.readObject() instanceof List<?> list) {
                return (List<T>) list;
            }
            throw new DataPersistenceException("Unexpected data format in " + target.getFileName());
        } catch (IOException | ClassNotFoundException e) {
            throw new DataPersistenceException("Failed to load data from " + target.getFileName(), e);
        }
    }
}
