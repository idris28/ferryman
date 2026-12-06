package demo;

import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.math.BigDecimal;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The app's one place for JSON settings: amounts are written as strings, so clients never lose precision. */
@Configuration
public class JacksonConfig {

    @Bean
    SimpleModule amountsAsStrings() {
        SimpleModule module = new SimpleModule("amounts");
        module.addSerializer(BigDecimal.class, ToStringSerializer.instance);
        return module;
    }
}
