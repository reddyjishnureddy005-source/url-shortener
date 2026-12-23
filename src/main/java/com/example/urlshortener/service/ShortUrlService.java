package com.example.urlshortener.service;

import com.example.urlshortener.model.UrlEntity;
import com.example.urlshortener.repository.UrlRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ShortUrlService {

    public record ShortUrlResponse(String shortUrl, String shortCode, String createdAt) {
    }

    public static class ShortNotFoundException extends RuntimeException {
        public ShortNotFoundException(String shortCode) {
            super("short_not_found: " + shortCode);
        }
    }

    private static final String BASE_URL = "http://localhost:8080";
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final UrlRepository urlRepository;

    public ShortUrlService(UrlRepository urlRepository) {
        this.urlRepository = urlRepository;
    }

    public ShortUrlResponse shortenUrl(String originalUrl) {
        if (originalUrl == null || (!originalUrl.startsWith("http://") && !originalUrl.startsWith("https://"))) {
            throw new IllegalArgumentException("invalid_url");
        }
        String shortCode = generateShortCode();
        UrlEntity entity = new UrlEntity(originalUrl, shortCode, null);
        urlRepository.save(entity);
        String createdAt = DateTimeFormatter.ISO_INSTANT
                .format(entity.getCreatedAt().toInstant(ZoneOffset.UTC));
        return new ShortUrlResponse(BASE_URL + "/" + shortCode, shortCode, createdAt);
    }

    @Transactional
    public String redirectToOriginal(String shortCode) {
        Optional<UrlEntity> entity = urlRepository.findByShortCode(shortCode);
        if (entity.isEmpty()) {
            throw new ShortNotFoundException(shortCode);
        }
        int updated = urlRepository.incrementClickCount(shortCode);
        if (updated == 0) {
            throw new ShortNotFoundException(shortCode);
        }
        return entity.get().getOriginalUrl();
    }

    private String generateShortCode() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(ALPHABET.charAt(ThreadLocalRandom.current().nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
