package com.rikkei.smarthub.observability.config;

import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import org.springframework.ai.chat.client.advisor.ObservationChatClientAdvisor;
import org.springframework.ai.observation.conventions.GenAiObservationConvention;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LangfuseObservationConfig {

    @Value("${langfuse.enabled:true}")
    private boolean enabled;

    @Bean
    public ObservationChatClientAdvisor observationChatClientAdvisor(ObservationRegistry observationRegistry) {
        if (!enabled) {
            return null;
        }
        return new ObservationChatClientAdvisor(observationRegistry);
    }

    @Bean
    public GenAiObservationConvention genAiObservationConvention() {
        return new GenAiObservationConvention();
    }
}