package com.medicare.Storage;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

public interface StorageHandler {
    <T extends Serializable> void save(String filePath, List<T> data);

    <T extends Serializable> List<T> load(String filePath);

    default void saveAll(Map<String, List<? extends Serializable>> batch) {
        for (Map.Entry<String, List<? extends Serializable>> entry : batch.entrySet()) {
            save(entry.getKey(), entry.getValue());
        }
    }

    default String getFileExtension() {
        return "";
    }
}
