
package com.miracle.aihelpdesk.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AIConfig {

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder,
            SessionService sessionService) {

        return builder
                .defaultAdvisors(
                        SessionAdvisors.builder(sessionService).build()
                )
                .build();
    }
}
