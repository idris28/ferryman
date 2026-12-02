package demo;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The fixable part: the recipe leaves this Boot 3 customizer behind (see the jackson3 fixture). */
@Configuration
class JacksonConfig {

    @Bean
    Jackson2ObjectMapperBuilderCustomizer skipNullFields() {
        return builder -> builder.serializationInclusion(JsonInclude.Include.NON_NULL);
    }
}
