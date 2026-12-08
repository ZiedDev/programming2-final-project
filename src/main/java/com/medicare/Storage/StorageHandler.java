package com.medicare.Storage;

import com.medicare.Exceptions.DataPersistenceException;

import java.io.Serializable;
import java.util.List;

public interface StorageHandler {
    <T extends Serializable> void save(String filePath, List<T> data) throws DataPersistenceException;

    <T extends Serializable> List<T> load(String filePath) throws DataPersistenceException;

    default String getFileExtension() {
        return "";
    }
}
