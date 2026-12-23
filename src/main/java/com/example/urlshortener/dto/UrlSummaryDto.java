package com.example.urlshortener.dto;

public record UrlSummaryDto(String shortCode, String originalUrl, Long clickCount, String createdAt) {
}
