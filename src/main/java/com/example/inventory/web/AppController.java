package com.example.inventory.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AppController {

    @GetMapping("/app")
    public String app(Model model, Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "guest";
        String authorities = authentication != null
                ? authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .sorted()
                    .reduce((a, b) -> a + ", " + b).orElse("")
                : "";
        model.addAttribute("username", username);
        model.addAttribute("authorities", authorities);
        return "app";
    }
}
