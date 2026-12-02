package demo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

/** Injects the app's mapper directly and handles the checked Jackson 2 exception. */
@Service
public class OrderJsonService {

    private final ObjectMapper objectMapper;

    OrderJsonService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(Order order) {
        try {
            return objectMapper.writeValueAsString(order);
        }
        catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not write order " + order.id(), ex);
        }
    }
}
