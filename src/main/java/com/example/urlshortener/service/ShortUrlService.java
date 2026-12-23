package com.example.urlshortener.service;

import com.example.urlshortener.dto.UrlStatsDto;
import com.example.urlshortener.dto.UrlSummaryDto;
import com.example.urlshortener.model.UrlEntity;
import com.example.urlshortener.repository.UrlRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ShortUrlService {

    public record ShortUrlResponse(String shortUrl, String shortCode, String createdAt) {
    }

    public static class ShortNotFoundException extends RuntimeException {
        private final String shortCode;

        public ShortNotFoundException(String shortCode) {
            super("short_not_found: " + shortCode);
            this.shortCode = shortCode;
        }

        public String getShortCode() {
            return shortCode;
        }
    }

    public static class DuplicateAliasException extends RuntimeException {
        private final String alias;

        public DuplicateAliasException(String alias) {
            super("duplicate_alias: " + alias);
            this.alias = alias;
        }

        public String getAlias() {
            return alias;
        }
    }

    private static final String BASE_URL = "http://localhost:8080";
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final UrlRepository urlRepository;

    public ShortUrlService(UrlRepository urlRepository) {
        this.urlRepository = urlRepository;
    }

    public void validateUrl(String url) {
        if (url == null || url.length() >= 2000
                || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            throw new IllegalArgumentException("URL must start with http:// or https://");
        }
    }

    public ShortUrlResponse shortenUrl(String originalUrl) {
        return shortenUrl(originalUrl, null);
    }

    public ShortUrlResponse shortenUrl(String originalUrl, @Nullable String customAlias) {
        validateUrl(originalUrl);
        String alias = (customAlias == null || customAlias.isBlank()) ? null : customAlias.trim();

        if (alias != null) {
            UrlEntity entity = new UrlEntity(originalUrl, alias, alias);
            try {
                urlRepository.saveAndFlush(entity);
            } catch (DataIntegrityViolationException e) {
                throw new DuplicateAliasException(alias);
            }
            return toResponse(entity, alias);
        }

        for (int attempt = 0; attempt < 5; attempt++) {
            String shortCode = generateShortCode();
            UrlEntity entity = new UrlEntity(originalUrl, shortCode, null);
            try {
                urlRepository.saveAndFlush(entity);
                return toResponse(entity, shortCode);
            } catch (DataIntegrityViolationException e) {
                // extremely unlikely short code collision; retry with a new code
            }
        }
        throw new IllegalStateException("Could not generate a unique short code");
    }

    private ShortUrlResponse toResponse(UrlEntity entity, String code) {
        String createdAt = DateTimeFormatter.ISO_INSTANT
                .format(entity.getCreatedAt().toInstant(ZoneOffset.UTC));
        return new ShortUrlResponse(BASE_URL + "/" + code, code, createdAt);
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

    @Transactional(readOnly = true)
    public UrlStatsDto getStats(String shortCode) {
        UrlEntity entity = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortNotFoundException(shortCode));
        String createdAt = DateTimeFormatter.ISO_INSTANT
                .format(entity.getCreatedAt().toInstant(ZoneOffset.UTC));
        return new UrlStatsDto(entity.getClickCount(), createdAt);
    }

    @Transactional
    public void deleteUrl(String shortCode) {
        UrlEntity entity = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortNotFoundException(shortCode));
        urlRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<UrlSummaryDto> getAllUrls() {
        return urlRepository.findAll().stream()
                .map(entity -> new UrlSummaryDto(
                        entity.getShortCode(),
                        entity.getOriginalUrl(),
                        entity.getClickCount(),
                        DateTimeFormatter.ISO_INSTANT
                                .format(entity.getCreatedAt().toInstant(ZoneOffset.UTC))))
                .toList();
    }

    private String generateShortCode() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(ALPHABET.charAt(ThreadLocalRandom.current().nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
