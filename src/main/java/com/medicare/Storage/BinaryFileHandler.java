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
import java.util.List;

public class BinaryFileHandler implements StorageHandler {

    @Override
    public String getFileExtension() {
        return ".dat";
    }

    @Override
    public <T extends Serializable> void save(String filePath, List<T> data) throws DataPersistenceException {
        if (data == null) {
            throw new IllegalArgumentException("Data list cannot be null");
        }

        Path target = Path.of(filePath);
        Path tempFile = target.resolveSibling(target.getFileName() + ".tmp");

        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(tempFile))) {
                oos.writeObject(new ArrayList<>(data));
            }

            Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Keep original persistence failure as primary cause
            }
            throw new DataPersistenceException("Failed to save data to " + target.getFileName(), e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Serializable> List<T> load(String filePath) throws DataPersistenceException {
        Path target = Path.of(filePath);
        if (!Files.exists(target)) {
            return new ArrayList<>();
        }

        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(target))) {
            Object obj = ois.readObject();
            if (obj instanceof List<?>) {
                return (List<T>) obj;
            }
            throw new DataPersistenceException("Unexpected data format in " + target.getFileName());
        } catch (IOException | ClassNotFoundException e) {
            throw new DataPersistenceException("Failed to load data from " + target.getFileName(), e);
        }
    }
}
