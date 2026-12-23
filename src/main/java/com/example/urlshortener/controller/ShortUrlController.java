package com.example.urlshortener.controller;

import com.example.urlshortener.dto.UrlStatsDto;
import com.example.urlshortener.dto.UrlSummaryDto;
import com.example.urlshortener.service.ShortUrlService;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
public class ShortUrlController {

    public record ShortenRequest(String originalUrl, String customAlias) {
    }

    private final ShortUrlService shortUrlService;

    public ShortUrlController(ShortUrlService shortUrlService) {
        this.shortUrlService = shortUrlService;
    }

    @PostMapping("/api/v1/shorten")
    public ResponseEntity<ShortUrlService.ShortUrlResponse> shorten(@RequestBody ShortenRequest request) {
        shortUrlService.validateUrl(request.originalUrl());
        ShortUrlService.ShortUrlResponse response =
                shortUrlService.shortenUrl(request.originalUrl(), request.customAlias());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/v1/urls")
    public ResponseEntity<List<UrlSummaryDto>> listUrls() {
        return ResponseEntity.ok(shortUrlService.getAllUrls());
    }

    @DeleteMapping("/api/v1/urls/{shortCode}")
    public ResponseEntity<Void> deleteUrl(@PathVariable String shortCode) {
        shortUrlService.deleteUrl(shortCode);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/stats/{shortCode}")
    public ResponseEntity<UrlStatsDto> stats(@PathVariable String shortCode) {
        return ResponseEntity.ok(shortUrlService.getStats(shortCode));
    }

    @GetMapping("/{shortCode:[A-Za-z0-9_-]+}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
        String originalUrl = shortUrlService.redirectToOriginal(shortCode);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(originalUrl))
                .build();
    }
}
