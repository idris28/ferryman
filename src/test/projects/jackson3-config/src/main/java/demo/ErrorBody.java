package demo;

import org.springframework.http.HttpStatus;

public record ErrorBody(HttpStatus status, String message, String hint) {}
