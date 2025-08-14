package com.caih.aippt.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.http.client.HttpClient;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.TrustAllStrategy;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.ssl.SSLContextBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
public class Http {
    private RestTemplate restTemplate;
    private HttpHeaders headers;

    public Http(HttpHeaders headers) throws Exception {
        HttpClient httpClient = HttpClients.custom()
                .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                .setSSLContext(SSLContextBuilder.create()
                        .loadTrustMaterial(TrustAllStrategy.INSTANCE)
                        .build())
                .build();
        new HttpComponentsClientHttpRequestFactory(httpClient);
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        this.restTemplate = new RestTemplate(factory);
        this.headers = headers;
    }
    public void setHeader(String name, String value) {
        headers.set(name, value);
    }

    public <T> ResponseEntity<T> get(String url, Map parameters, Class<T> responseType) {
        return request(HttpMethod.GET, url, parameters, headers, null, responseType);
    }

    public <T> ResponseEntity<T> post(String url, HttpHeaders headers, Object requestBody, Class<T> responseType) {
        return request(HttpMethod.POST, url, null, headers, requestBody, responseType);
    }

    public <T> ResponseEntity<T> post(String url, Object requestBody, Class<T> responseType) {
        return request(HttpMethod.POST, url, null, headers, requestBody, responseType);
    }

    private <T> ResponseEntity<T> request(HttpMethod method, String url, Map parameters, HttpHeaders headers, Object requestBody, Class<T> responseType) {
        try {
            HttpEntity<?> entity = new HttpEntity(requestBody, headers);
            if (MapUtils.isNotEmpty(parameters)) {
                url += "?" + parameters.keySet().stream().map(key -> String.format("%s={%s}", key, key)).collect(Collectors.joining("&"));
                return restTemplate.exchange(url, method, entity, responseType, parameters);
            }
            return restTemplate.exchange(url, method, entity, responseType);
        } catch (Exception e) {
            log.error("{} {}", method, url, e);
            throw e;
        }
    }

}
