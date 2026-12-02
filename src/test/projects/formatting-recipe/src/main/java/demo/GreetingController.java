package demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class GreetingController {

	private final Greeter greeter;

	GreetingController(Greeter greeter) {
		this.greeter = greeter;
	}

	@GetMapping("/greet")
	String greet(@RequestParam String name) {
		return greeter.greet(name);
	}

}
