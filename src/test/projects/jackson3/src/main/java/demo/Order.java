package demo;

import java.time.LocalDate;

public record Order(long id, LocalDate placedOn, Money total, String note) {
}
