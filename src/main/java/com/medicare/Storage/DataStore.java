package com.medicare.Storage;

import com.medicare.Exceptions.DataPersistenceException;

import java.io.File;
import java.io.Serializable;
import java.util.List;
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

    public List<T> load() throws DataPersistenceException {
        return handler.load(filePath);
    }

    public void save(List<T> data) throws DataPersistenceException {
        handler.save(filePath, data);
    }

    public String getFilePath() {
        return filePath;
    }
}
