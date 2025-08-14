package com.caih.aippt.util;


import java.util.*;

public class ListWrapper implements Iterable<MapWrapper> {
    private List list;

    public ListWrapper(List list) {
        this.list = Optional.ofNullable(list).orElse(Collections.emptyList());
    }

    public List get() {
        return list;
    }

    public MapWrapper get(int index) {
        Object object = list.get(index);
        if (object instanceof Map) {
            return new MapWrapper((Map) object);
        }
        return new MapWrapper(null);
    }

    public int size() {
        return list.size();
    }

    @Override
    public Iterator<MapWrapper> iterator() {
        return new Iterator<MapWrapper>() {
            private int index = 0;

            @Override
            public boolean hasNext() {
                return index < size();
            }

            @Override
            public MapWrapper next() {
                Object object = list.get(index++);
                if (object instanceof Map) {
                    return new MapWrapper((Map) object);
                }
                return new MapWrapper(null);
            }
        };
    }

    @Override
    public String toString() {
        return list.toString();
    }
}
