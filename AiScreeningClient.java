package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.config.AiServiceProperties;
import com.healthcare.healthcaremanagement.dto.AiScreenResponse;
import com.healthcare.healthcaremanagement.exception.AiServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class AiScreeningClient {

    private static final Logger log = LoggerFactory.getLogger(AiScreeningClient.class);

    private final RestClient restClient;
    private final AiServiceProperties properties;

    public AiScreeningClient(AiServiceProperties properties) {
        this.properties = properties;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getConnectTimeoutMs());
        factory.setReadTimeout(properties.getTimeoutMs());

        this.restClient = RestClient.builder()
                .baseUrl(properties.getUrl())
                .requestFactory(factory)
                .build();
    }

    public AiScreenResponse screen(byte[] fileBytes, String filename, String contentType) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() { return filename; }
        });

        try {
            log.info("Sending AI screen request: url={}, filename={}, apiKey={}", 
                     properties.getUrl(), filename, properties.getApiKey());

            AiScreenResponse response = restClient.post()
                    .uri("/api/ai/screen")
                    .header("X-API-Key", properties.getApiKey())
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(AiScreenResponse.class);

            if (response == null || response.getStatus() == null) {
                throw new AiServiceException.InvalidResponse("AI service returned an empty or malformed response.", null);
            }
            return response;

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 401) {
                log.error("AI service rejected the API key (401). Check ai.service.api-key.");
                throw new AiServiceException.Auth("AI service rejected the request (unauthorized).", e);
            } else if (e.getStatusCode().value() == 400 || e.getStatusCode().value() == 422) {
                log.error("AI service rejected the image (400/422). Response: {}", e.getResponseBodyAsString());
                throw new AiServiceException.BadRequest("AI service rejected the image as unsupported or invalid.", e);
            }
            log.error("AI service 4xx: {} Body: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new AiServiceException.BadRequest("AI service rejected the request with status " + e.getStatusCode(), e);

        } catch (HttpServerErrorException e) {
            log.error("AI service 5xx. Response: {}", e.getResponseBodyAsString());
            throw new AiServiceException.Internal("AI service encountered an internal error.", e);

        } catch (ResourceAccessException e) {
            log.warn("AI service unreachable or timed out: {}", e.getMessage());
            throw new AiServiceException.Unavailable("AI service is currently unavailable.", e);

        } catch (RestClientException e) {
            log.error("RestClientException (Parse error or unexpected): {}", e.getMessage(), e);
            throw new AiServiceException.InvalidResponse("Unexpected response from AI service: " + e.getMessage(), e);

        } catch (Exception e) {
            log.error("Unexpected error calling AI service: {}", e.getMessage(), e);
            throw new AiServiceException.InvalidResponse("Unexpected response from AI service.", e);
        }
    }

    public boolean isHealthy() {
        try {
            restClient.get().uri("/health").retrieve().toBodilessEntity();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}