package com.caih.aippt.util;

import java.time.LocalDateTime;
import java.util.*;

public class MapWrapper {
    private Map map;

    public MapWrapper(Map map) {
        this.map = Optional.ofNullable(map).orElse(Collections.emptyMap());
    }

    public Map get() {
        return map;
    }

    public Object getObject(Object key) {
        return map.get(key);
    }

    public MapWrapper getMap(Object key) {
        Object object = getObject(key);
        if (object instanceof Map) {
            return new MapWrapper((Map) object);
        }
        return new MapWrapper(new HashMap());
    }

    public ListWrapper getList(Object key) {
        Object object = getObject(key);
        if (object instanceof List) {
            return new ListWrapper((List) object);
        }
        return new ListWrapper(null);
    }

    public String getString(Object key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        return value.toString();
    }

    public Boolean getBoolean(Object key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof Boolean) {
            return (Boolean) value;
        }

        return "true".equalsIgnoreCase(value.toString());
    }

    public Integer getInt(Object key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof Number) {
            return ((Number) value).intValue();
        }

        try {
            return Integer.parseInt(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public Float getFloat(String key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof Number) {
            return ((Number) value).floatValue();
        }

        try {
            return Float.parseFloat(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public Double getDouble(String key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        try {
            return Double.parseDouble(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public Long getLong(Object key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof Number) {
            return ((Number) value).longValue();
        }

        try {
            return Long.parseLong(value.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public LocalDateTime getLocalDateTime(String key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }

        return null;
    }

    public Date getDate(String key) {
        Object value = getObject(key);
        if (value == null) {
            return null;
        }

        if (value instanceof Date) {
            return (Date) value;
        }

        return null;
    }

    @Override
    public String toString() {
        return map.toString();
    }
}
