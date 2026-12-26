package com.krikbuzz.live.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Objects;

@Configuration
public class GeminiClientConfiguration {

    @Bean
    public RestClient geminiRestClient(
            RestClient.Builder builder,
            @Value("${app.gemini.base-url}") String baseUrl) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                Objects.requireNonNull(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()));
        requestFactory.setReadTimeout(Objects.requireNonNull(Duration.ofSeconds(8)));
        return builder.clone()
                .baseUrl(Objects.requireNonNull(baseUrl))
                .requestFactory(requestFactory)
                .build();
    }
}
