package demo;

import demo.api.FundsApi;
import demo.api.model.Fund;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Implements the interface openapi-generator writes from src/main/resources/api/funds.yaml. */
@RestController
public class FundsController implements FundsApi {

    private final Map<String, Fund> funds = new ConcurrentHashMap<>(
            Map.of("EUR", new Fund("EUR", "Euro fund", 100)));

    @Override
    public ResponseEntity<Fund> getFund(String code) {
        Fund fund = funds.get(code);
        return fund == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(fund);
    }

    @Override
    public ResponseEntity<Fund> createFund(Fund fund) {
        funds.put(fund.getCode(), fund);
        return ResponseEntity.status(HttpStatus.CREATED).body(fund);
    }
}
