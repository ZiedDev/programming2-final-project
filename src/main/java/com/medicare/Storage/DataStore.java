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
        try {
            handler.save(filePath, data);
        } catch (DataPersistenceException e) {
            reloadInto(this, data, e);
            throw e;
        }
    }

    public static void saveAll(Map<? extends DataStore<?>, ? extends List<? extends Serializable>> entries) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Map<String, List<? extends Serializable>> batch = new LinkedHashMap<>();
        StorageHandler handler = null;
        for (Map.Entry<? extends DataStore<?>, ? extends List<? extends Serializable>> entry : entries.entrySet()) {
            DataStore<?> store = Objects.requireNonNull(entry.getKey(), "DataStore cannot be null");
            List<? extends Serializable> data = Objects.requireNonNull(entry.getValue(), "Data list cannot be null");
            if (handler == null) {
                handler = store.handler;
            }
            batch.put(store.filePath, data);
        }
        try {
            handler.saveAll(batch);
        } catch (DataPersistenceException e) {
            for (Map.Entry<? extends DataStore<?>, ? extends List<? extends Serializable>> entry : entries.entrySet()) {
                reloadInto(entry.getKey(), entry.getValue(), e);
            }
            throw e;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Serializable> void reloadInto(
            DataStore<T> store, List<?> target, DataPersistenceException original) {
        try {
            List<T> fresh = store.handler.load(store.filePath);
            List<T> list = (List<T>) target;
            list.clear();
            list.addAll(fresh);
        } catch (DataPersistenceException reloadEx) {
            original.addSuppressed(reloadEx);
        }
    }

    public String getFilePath() {
        return filePath;
    }
}
