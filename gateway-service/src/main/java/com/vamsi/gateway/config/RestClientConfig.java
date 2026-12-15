package com.vamsi.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * One RestClient per downstream service. In Kubernetes the base URLs resolve
 * through cluster DNS (http://employee-service, http://department-service).
 */
@Configuration
public class RestClientConfig {

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return factory;
    }

    @Bean
    public RestClient employeeClient(@Value("${services.employee.url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).requestFactory(timeouts()).build();
    }

    @Bean
    public RestClient departmentClient(@Value("${services.department.url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).requestFactory(timeouts()).build();
    }
}
