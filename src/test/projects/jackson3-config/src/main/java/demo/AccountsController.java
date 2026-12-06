package demo;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountsController {

    private final Map<String, BigDecimal> balances = Map.of("a1", new BigDecimal("1234567890.12"));

    @GetMapping("/accounts/{id}")
    public ResponseEntity<?> balance(@PathVariable String id) {
        BigDecimal balance = balances.get(id);
        if (balance == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorBody(HttpStatus.NOT_FOUND, "No account " + id, null));
        }
        return ResponseEntity.ok(Map.of("id", id, "balance", balance));
    }

    @GetMapping("/accounts/{id}/close")
    public ResponseEntity<ErrorBody> close(@PathVariable String id) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorBody(HttpStatus.CONFLICT, "Account " + id + " has a balance", "transfer it first"));
    }
}
