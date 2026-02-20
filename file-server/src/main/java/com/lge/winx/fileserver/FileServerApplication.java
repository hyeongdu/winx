package com.lge.winx.fileserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
        "com.lge.winx.fileserver",
        "com.lge.winx.attachment"
})
@ConfigurationPropertiesScan(basePackages = {
        "com.lge.winx.fileserver",
        "com.lge.winx.attachment"
})
@EntityScan(basePackages = "com.lge.winx.attachment.persistence.entity")
@EnableJpaRepositories(basePackages = "com.lge.winx.attachment.persistence.repository")
public class FileServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(FileServerApplication.class, args);
    }
}
