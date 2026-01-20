package demo.demo.controller;

import demo.demo.dto.CheckoutRequest;
import demo.demo.dto.CheckoutResponse;
import demo.demo.service.CheckoutService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
@CrossOrigin(origins = "http://localhost:4200")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping
    public CheckoutResponse checkout(@RequestBody CheckoutRequest req) {
        return checkoutService.checkout(req);
    }
}
