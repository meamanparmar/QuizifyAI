// // package com.AskViaGpt.AQuizProject.config;

// // import org.springframework.context.annotation.Bean;
// // import org.springframework.context.annotation.Configuration;
// // import org.springframework.web.reactive.function.client.WebClient;

// // @Configuration
// // public class WebClientConfig {

// //       @Bean
// //     public WebClient ollamaWebClient() {
// //         return WebClient.builder()
// //                 .baseUrl("http://localhost:11434") // Ollama server
// //                 .build();
// //     }
// // }



// // WebClientConfig.java

// package com.AskViaGpt.AQuizProject.config;

// import io.netty.channel.ChannelOption;
// import io.netty.handler.timeout.ReadTimeoutHandler;
// import io.netty.handler.timeout.WriteTimeoutHandler;
// import java.time.Duration;
// import java.util.concurrent.TimeUnit;
// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.context.annotation.Bean;
// import org.springframework.context.annotation.Configuration;
// import org.springframework.http.client.reactive.ReactorClientHttpConnector;
// import org.springframework.web.reactive.function.client.ExchangeStrategies;
// import org.springframework.web.reactive.function.client.WebClient;
// import reactor.netty.http.client.HttpClient;

// @Configuration
// public class WebClientConfig {

//     @Value("${ollama.base-url}")
//     private String ollamaBaseUrl;

//     @Value("${client.connect.timeout.ms:5000}")
//     private int connectTimeoutMs;

//     @Value("${client.response.timeout.ms:60000}")
//     private long responseTimeoutMs;

//     @Value("${client.read.timeout.ms:60000}")
//     private long readTimeoutMs;

//     @Value("${client.write.timeout.ms:60000}")
//     private long writeTimeoutMs;

//     @Bean
//     public WebClient ollamaWebClient() {
//         HttpClient httpClient = HttpClient.create()
//                 .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
//                 .responseTimeout(Duration.ofMillis(responseTimeoutMs))
//                 .doOnConnected(conn -> conn
//                         .addHandlerLast(new ReadTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS))
//                         .addHandlerLast(new WriteTimeoutHandler(writeTimeoutMs, TimeUnit.MILLISECONDS)));

//         ExchangeStrategies strategies = ExchangeStrategies.builder()
//                 .codecs(config -> config.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
//                 .build();

//         return WebClient.builder()
//                 .baseUrl(ollamaBaseUrl)
//                 .clientConnector(new ReactorClientHttpConnector(httpClient))
//                 .exchangeStrategies(strategies)
//                 .defaultHeader("Content-Type", "application/json")
//                 .build();
//     }
// }


package com.AskViaGpt.AQuizProject.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
@Configuration
public class WebClientConfig {

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${client.connect.timeout.ms:5000}")
    private int connectTimeoutMs;

    @Value("${client.response.timeout.ms:60000}")
    private long defaultResponseTimeoutMs;

    @Value("${client.read.timeout.ms:60000}")
    private long defaultReadTimeoutMs;

    @Value("${client.write.timeout.ms:60000}")
    private long writeTimeoutMs;

    @Bean
    public WebClient ollamaWebClient() {
        return buildWebClient(defaultReadTimeoutMs, defaultResponseTimeoutMs);
    }

    public WebClient buildWebClient(long readTimeoutMs, long responseTimeoutMs) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
                .responseTimeout(Duration.ofMillis(responseTimeoutMs))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(writeTimeoutMs, TimeUnit.MILLISECONDS)));

        ExchangeStrategies strategies = ExchangeStrategies.builder()
                .codecs(config -> config.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();

        return WebClient.builder()
                .baseUrl(ollamaBaseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .exchangeStrategies(strategies)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    public long getDefaultReadTimeoutMs() {
        return defaultReadTimeoutMs;
    }

    public long getDefaultResponseTimeoutMs() {
        return defaultResponseTimeoutMs;
    }
}
