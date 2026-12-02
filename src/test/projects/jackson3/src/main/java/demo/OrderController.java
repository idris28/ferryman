package demo;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OrderController {

    @GetMapping("/orders/{id}")
    Order order(@PathVariable long id) {
        return new Order(id, LocalDate.of(2026, 12, 1), new Money(new BigDecimal("12.5"), "INR"), null);
    }
}
