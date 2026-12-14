package com.healthcare.healthcaremanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ai.service")
public class AiServiceProperties {

    /** Base URL of the FastAPI service, e.g. http://localhost:8000 */
    private String url = "http://localhost:8000";

    /** Shared API key sent as X-API-Key header. */
    private String apiKey = "dev-only-key-change-me";

    /** TCP connect timeout in milliseconds. */
    private int connectTimeoutMs = 5000;

    /** Total read timeout in milliseconds. */
    private int timeoutMs = 30000;

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }

    public int getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
}