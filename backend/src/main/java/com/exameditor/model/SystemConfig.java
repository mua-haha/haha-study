package com.exameditor.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Comment;

@Entity
@Table(name = "system_config")
@Comment("系统配置表（键值对存储）")
public class SystemConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Comment("配置ID")
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    @Comment("配置键名")
    private String configKey;

    @Column(columnDefinition = "TEXT")
    @Comment("配置值")
    private String configValue;

    public SystemConfig() {}

    public SystemConfig(String configKey, String configValue) {
        this.configKey = configKey;
        this.configValue = configValue;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }
    public String getConfigValue() { return configValue; }
    public void setConfigValue(String configValue) { this.configValue = configValue; }
}
