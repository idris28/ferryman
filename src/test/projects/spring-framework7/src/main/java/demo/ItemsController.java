package demo;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ItemsController {

    private final RequestLoggingFilter filter;

    public ItemsController(RequestLoggingFilter filter) {
        this.filter = filter;
    }

    @GetMapping("/items")
    public List<String> items() {
        return List.of("anchor", "rope");
    }

    @PostMapping("/items")
    public Map<String, Object> add(@RequestBody Map<String, Object> item) {
        return item;
    }

    @GetMapping("/audit")
    public List<String> audit() {
        return filter.log();
    }
}
