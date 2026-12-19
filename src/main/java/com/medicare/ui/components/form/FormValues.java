package com.medicare.ui.components.form;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class FormValues {
    private final Map<String, Object> values;

    FormValues(Map<String, Object> values) {
        this.values = values;
    }

    public String getString(String key) {
        Object val = values.get(key);
        return val == null ? "" : val.toString();
    }

    public int getInt(String key) {
        Object val = values.get(key);
        if (val instanceof Number n) return n.intValue();
        return Integer.parseInt(getString(key));
    }

    public double getDouble(String key) {
        Object val = values.get(key);
        if (val instanceof Number n) return n.doubleValue();
        return Double.parseDouble(getString(key));
    }

    public LocalDate getDate(String key) {
        return (LocalDate) values.get(key);
    }

    public boolean getBoolean(String key) {
        Object val = values.get(key);
        return Boolean.TRUE.equals(val);
    }
    
    public List<String> getList(String key) {
        Object val = values.get(key);
        return val instanceof List<?> ? (List<String>) val : List.of();
    }
}
