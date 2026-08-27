package com.rikkei.smarthub.config;

import com.langfuse.Langfuse;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.exporter.otlp.trace.OtlpGrpcSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.semconv.resource.attributes.ResourceAttributes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LangfuseConfig {

    @Value("${langfuse.public-key:}")
    private String publicKey;

    @Value("${langfuse.secret-key:}")
    private String secretKey;

    @Value("${langfuse.host:https://cloud.langfuse.com}")
    private String host;

    @Value("${langfuse.enabled:true}")
    private boolean enabled;

    @Bean
    public Langfuse langfuse() {
        if (!enabled || publicKey.isBlank() || secretKey.isBlank()) {
            return null;
        }
        return new Langfuse.Builder()
                .publicKey(publicKey)
                .secretKey(secretKey)
                .host(host)
                .build();
    }

    @Bean
    public OpenTelemetry openTelemetry() {
        if (!enabled || publicKey.isBlank() || secretKey.isBlank()) {
            return OpenTelemetry.noop();
        }

        String endpoint = host + "/api/public/otel/v1/traces";

        OtlpGrpcSpanExporter exporter = OtlpGrpcSpanExporter.builder()
                .setEndpoint(endpoint)
                .addHeader("Authorization", "Basic " + java.util.Base64.getEncoder()
                        .encodeToString((publicKey + ":" + secretKey).getBytes()))
                .build();

        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(BatchSpanProcessor.builder(exporter).build())
                .setResource(Resource.getDefault()
                        .merge(Resource.create(io.opentelemetry.api.common.Attributes.of(
                                ResourceAttributes.SERVICE_NAME, "smarthub"))))
                .build();

        return OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .buildAndRegisterGlobal();
    }
}