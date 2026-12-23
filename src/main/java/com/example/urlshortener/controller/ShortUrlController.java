package com.example.urlshortener.controller;

import com.example.urlshortener.service.ShortUrlService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;

@RestController
public class ShortUrlController {

    public record ShortenRequest(String originalUrl, String customAlias) {
    }

    private final ShortUrlService shortUrlService;

    public ShortUrlController(ShortUrlService shortUrlService) {
        this.shortUrlService = shortUrlService;
    }

    @PostMapping("/api/v1/shorten")
    public ResponseEntity<?> shorten(@RequestBody ShortenRequest request) {
        try {
            shortUrlService.validateUrl(request.originalUrl());
            ShortUrlService.ShortUrlResponse response =
                    shortUrlService.shortenUrl(request.originalUrl(), request.customAlias());
            return ResponseEntity.ok(response);
        } catch (ShortUrlService.DuplicateAliasException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "duplicate_alias",
                            "message", "The alias '" + e.getAlias() + "' is already taken."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "invalid_url", "message", "URL must start with http:// or https://"));
        }
    }

    @GetMapping("/{shortCode}")
    public ResponseEntity<?> redirect(@PathVariable String shortCode) {
        try {
            String originalUrl = shortUrlService.redirectToOriginal(shortCode);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(originalUrl))
                    .build();
        } catch (ShortUrlService.ShortNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "short_not_found", "message", "No URL found for short code: " + shortCode));
        }
    }
}
