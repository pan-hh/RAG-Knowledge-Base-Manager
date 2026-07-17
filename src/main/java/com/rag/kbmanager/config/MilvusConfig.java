package com.rag.kbmanager.config;

import io.milvus.v2.client.ConnectConfig;
import io.milvus.v2.client.MilvusClientV2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the Milvus vector database client.
 */
@Configuration
public class MilvusConfig {

    private static final Logger log = LoggerFactory.getLogger(MilvusConfig.class);

    @Value("${milvus.host:localhost}")
    private String host;

    @Value("${milvus.port:19530}")
    private int port;

    @Bean(destroyMethod = "close")
    public MilvusClientV2 milvusClient() {
        String uri = "http://" + host + ":" + port;
        log.info("Connecting to Milvus at {}", uri);

        ConnectConfig config = ConnectConfig.builder()
                .uri(uri)
                .build();

        return new MilvusClientV2(config);
    }
}
