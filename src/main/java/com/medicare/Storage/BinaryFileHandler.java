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

        Path target = Path.of(filePath);
        Path tempFile = target.resolveSibling(target.getFileName() + ".tmp");

        try {
            writeTemp(target, tempFile, data);
            Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            deleteTempQuietly(tempFile);
            throw new DataPersistenceException("Failed to save data to " + target.getFileName(), e);
        }
    }

    @Override
    public void saveAll(Map<String, List<? extends Serializable>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }
        for (List<? extends Serializable> data : batch.values()) {
            if (data == null) {
                throw new IllegalArgumentException("Data list cannot be null");
            }
        }

        List<Path> tempFiles = new ArrayList<>();
        List<Path> targets = new ArrayList<>();
        try {
            // Stage all .tmp files before touching any .dat file
            for (Map.Entry<String, List<? extends Serializable>> entry : batch.entrySet()) {
                Path target = Path.of(entry.getKey());
                Path tempFile = target.resolveSibling(target.getFileName() + ".tmp");
                tempFiles.add(tempFile);
                targets.add(target);
                writeTemp(target, tempFile, entry.getValue());
            }

            for (int i = 0; i < tempFiles.size(); i++) {
                Files.move(tempFiles.get(i), targets.get(i), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            for (Path tempFile : tempFiles) {
                deleteTempQuietly(tempFile);
            }
            throw new DataPersistenceException("Failed to save batch data", e);
        }
    }

    private void writeTemp(Path target, Path tempFile, List<? extends Serializable> data) throws IOException {
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(tempFile))) {
            oos.writeObject(new ArrayList<>(data));
        }
    }

    private void deleteTempQuietly(Path tempFile) {
        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException ignored) {
            // Keep original persistence failure as primary cause
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Serializable> List<T> load(String filePath) {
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
