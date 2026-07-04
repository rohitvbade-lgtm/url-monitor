package com.mts.urlmonitor.config;

import java.net.http.HttpClient;
import java.time.Clock;
import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class HttpClientConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public HttpClient httpClient(MonitorProperties monitorProperties) {
        return HttpClient.newBuilder()
                .connectTimeout(monitorProperties.getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_2)
                .build();
    }

    @Bean(name = "monitoringExecutor")
    public Executor monitoringExecutor(MonitorProperties monitorProperties) {
        int poolSize = Math.max(2, monitorProperties.getMaxConcurrency());

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(poolSize);
        executor.setMaxPoolSize(poolSize);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("url-check-");
        executor.initialize();
        return executor;
    }
}
