package com.caih.aippt.dao;

import com.caih.aippt.entity.ThemesEntity;

import java.util.List;

public interface ThemesDao {

    Boolean add(ThemesEntity entity);

    Boolean delById(Object id);

    Boolean updById(ThemesEntity entity);

    ThemesEntity getById(Object id);

    ThemesEntity getByTheme(String theme);

    List<ThemesEntity> list(ThemesEntity entity);

}
