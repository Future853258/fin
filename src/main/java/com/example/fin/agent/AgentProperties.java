package com.example.fin.agent;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

//自动映射类
@Data
@ConfigurationProperties(prefix = "agent")
public class AgentProperties {
    private String baseUrl;
    private String apiKey;
    private String model = "deepseek-chat";
    private int maxSteps = 5;
    private int maxRows = 50;
    private int timeoutSeconds = 60;
}