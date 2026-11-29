package com.changeguard.target;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PingController {
    @GetMapping("/ping")   // utilise par le healthcheck Compose
    public String ping() { return "pong"; }
}
