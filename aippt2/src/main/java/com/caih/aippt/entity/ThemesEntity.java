package com.caih.aippt.entity;

import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Data
@Document("themes")
public class ThemesEntity {
    public String _id;

    @Field("id")
    private String id;

    private String type;
    private String content;
    private Integer quantity;
    private String color;
    private String theme;
    private String permission;
    private String coulm1;
    private String coulm2;
    private String coulm3;
    private String coulm4;
    private String coulm5;
}