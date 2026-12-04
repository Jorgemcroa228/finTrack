package com.fintrack.sunny;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SunnyController {

    @GetMapping("/sunny")
    public Map<String, String> sunny() {
        return Map.of("status", "ok");
    }
}
