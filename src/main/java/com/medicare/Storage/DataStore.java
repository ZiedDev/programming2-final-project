package com.medicare.Storage;

import com.medicare.Exceptions.DataPersistenceException;

import java.io.File;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DataStore<T extends Serializable> {
    private static final String DATA_DIRECTORY = "data";

    private final String filePath;
    private final StorageHandler handler;

    public DataStore(String fileName) {
        this(fileName, new BinaryFileHandler());
    }

    public DataStore(String fileName, StorageHandler handler) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name cannot be blank");
        }
        this.handler = Objects.requireNonNull(handler, "StorageHandler cannot be null");

        String ext = handler.getFileExtension();
        String fullName = (!ext.isEmpty() && !fileName.endsWith(ext)) ? fileName + ext : fileName;
        this.filePath = DATA_DIRECTORY + File.separator + fullName;
    }

    public List<T> load() {
        return handler.load(filePath);
    }

    public void save(List<T> data) {
        if (data == null) {
            throw new IllegalArgumentException("Data list cannot be null");
        }
        saveAll(Map.of(this, data));
    }

    public static void saveAll(Map<? extends DataStore<?>, ? extends List<? extends Serializable>> entries) {
        if (entries.isEmpty()) {
            return;
        }

        Map<String, List<? extends Serializable>> batch = new LinkedHashMap<>();
        StorageHandler handler = null;
        for (var e : entries.entrySet()) {
            DataStore<?> store = e.getKey();
            handler = store.handler;
            batch.put(store.filePath, e.getValue());
        }

        try {
            handler.saveAll(batch);
        } catch (DataPersistenceException ex) {
            for (var e : entries.entrySet()) {
                DataStore<?> store = e.getKey();
                store.reload(e.getValue());
            }
            throw ex;
        }
    }

    @SuppressWarnings("unchecked")
    private void reload(List<?> target) {
        try {
            List<T> list = (List<T>) target;
            list.clear();
            list.addAll(load());
        } catch (DataPersistenceException ignored) {
        }
    }

    public String getFilePath() {
        return filePath;
    }
}
