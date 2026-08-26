package com.innflow.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "innflow.upload")
public class UploadProperties {
    private String dir = "./uploads";
    private String urlPrefix = "/uploads";
}
