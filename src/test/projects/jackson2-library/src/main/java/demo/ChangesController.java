package demo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChangesController {

    private final ChangeTracker tracker;

    public ChangesController(ChangeTracker tracker) {
        this.tracker = tracker;
    }

    @PostMapping("/changes")
    public JsonNode changes(@RequestBody Map<String, String> versions) throws JsonProcessingException {
        return tracker.diff(versions.get("before"), versions.get("after"));
    }
}
