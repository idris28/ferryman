package demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PagesController {

    @GetMapping("/public")
    String publicPage() {
        return "public";
    }

    @GetMapping("/account")
    String account() {
        return "account";
    }

    @GetMapping("/admin")
    String admin() {
        return "admin";
    }
}
