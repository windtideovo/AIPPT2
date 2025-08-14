package com.caih.aippt.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Data
@Component
@ConfigurationProperties(prefix = "workflow")
public class WorkflowProperties extends HashMap<String, WorkflowProperties.Api> {
    @Data
    public static class Api {
        private String user;
        private String url;
        private String token;
    }
}
