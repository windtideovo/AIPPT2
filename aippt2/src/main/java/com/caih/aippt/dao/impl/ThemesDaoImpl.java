package com.caih.aippt.dao.impl;

import com.caih.aippt.dao.ThemesDao;
import com.caih.aippt.entity.ThemesEntity;
import com.mongodb.client.result.DeleteResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ThemesDaoImpl implements ThemesDao {
    @Autowired
    private MongoTemplate mongoTemplate;

    @Override
    public Boolean add(ThemesEntity entity) {
        mongoTemplate.insert(entity);
        return true;
    }

    @Override
    public Boolean delById(Object id) {
        DeleteResult result = mongoTemplate.remove(new Query(Criteria.where("_id").is(id)), ThemesEntity.class);
        return result.getDeletedCount() > 0;
    }

    @Override
    public Boolean updById(ThemesEntity entity) {
        Update update = new Update();
        if (entity.getId() != null) {
            update.set("id", entity.getId());
        }
        if (entity.getType() != null) {
            update.set("type", entity.getType());
        }
        if (entity.getContent() != null) {
            update.set("content", entity.getContent());
        }
        if (entity.getQuantity() != null) {
            update.set("quantity", entity.getQuantity());
        }
        if (entity.getColor() != null) {
            update.set("color", entity.getColor());
        }
        if (entity.getTheme() != null) {
            update.set("theme", entity.getTheme());
        }
        if (entity.getPermission() != null) {
            update.set("permission", entity.getPermission());
        }
        if (entity.getCoulm1() != null) {
            update.set("coulm1", entity.getCoulm1());
        }
        if (entity.getCoulm2() != null) {
            update.set("coulm2", entity.getCoulm2());
        }
        if (entity.getCoulm3() != null) {
            update.set("coulm3", entity.getCoulm3());
        }
        if (entity.getCoulm4() != null) {
            update.set("coulm4", entity.getCoulm4());
        }
        if (entity.getCoulm5() != null) {
            update.set("coulm5", entity.getCoulm5());
        }
        mongoTemplate.updateFirst(new Query(Criteria.where("_id").is(entity.get_id())),
                update,
                ThemesEntity.class);
        return true;
    }

    @Override
    public ThemesEntity getById(Object id) {
        return mongoTemplate.findById(id, ThemesEntity.class);
    }

    @Override
    public ThemesEntity getByTheme(String theme) {
        return mongoTemplate.findOne(new Query(Criteria.where("theme").is(theme)), ThemesEntity.class);
    }

    @Override
    public List<ThemesEntity> list(ThemesEntity entity) {
        Criteria criteria = new Criteria();
        if (entity.getTheme() != null) {
            criteria.and("theme").is(entity.getTheme());
        }
        return mongoTemplate.find(new Query(criteria), ThemesEntity.class);
    }

}
