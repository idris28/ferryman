package demo;

import org.springframework.stereotype.Component;

/**
 * Formatted with spaces and odd wrapping on purpose: spring-javaformat's validate goal
 * fails on it.
 */
@Component
public class Greeter {

	public String greet(String name) {
		return "Hello, " + name + "!";
	}

}
