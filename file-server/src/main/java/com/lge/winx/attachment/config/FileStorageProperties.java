package com.lge.winx.attachment.config;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.file")
public class FileStorageProperties {

    private String storageRoot;
    private Integer maxFileCount = 10;
    private List<String> allowedExtensions = new ArrayList<>();
}
