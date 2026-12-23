package com.example.urlshortener.service;

import com.example.urlshortener.dto.UrlStatsDto;
import com.example.urlshortener.dto.UrlSummaryDto;
import com.example.urlshortener.model.UrlEntity;
import com.example.urlshortener.repository.UrlRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    @Mock
    private UrlRepository urlRepository;

    @InjectMocks
    private ShortUrlService service;

    @Test
    void validateUrlAcceptsHttpAndHttpsUrls() {
        service.validateUrl("http://example.com");
        service.validateUrl("https://example.com/path?query=1#fragment");
        service.validateUrl("https://example.com/" + "a".repeat(1979));
    }

    @Test
    void validateUrlRejectsNullEmptyAndUnsupportedSchemes() {
        List<String> invalidUrls = List.of(
                "",
                "example.com/path",
                "ftp://example.com/file",
                "javascript:alert(1)",
                "mailto:user@example.com",
                "https://example.com/" + "a".repeat(1980)
        );
        for (String invalidUrl : invalidUrls) {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class, () -> service.validateUrl(invalidUrl));
            assertEquals("URL must start with http:// or https://", ex.getMessage());
        }

        IllegalArgumentException nullEx = assertThrows(
                IllegalArgumentException.class, () -> service.validateUrl(null));
        assertEquals("URL must start with http:// or https://", nullEx.getMessage());
    }

    @Test
    void shortenUrlStoresEntityAndReturnsLookupableCode() {
        String originalUrl = "https://example.com/very/long/path";
        ArgumentCaptor<UrlEntity> captor = ArgumentCaptor.forClass(UrlEntity.class);

        ShortUrlService.ShortUrlResponse response = service.shortenUrl(originalUrl);

        verify(urlRepository).saveAndFlush(captor.capture());
        UrlEntity saved = captor.getValue();
        String code = response.shortCode();

        assertNotNull(code);
        assertTrue(code.matches("[0-9a-zA-Z]{6}"), "expected a 6-character base-62 code");
        assertEquals(code, saved.getShortCode());
        assertEquals(originalUrl, saved.getOriginalUrl());
        assertNull(saved.getCustomAlias());
        assertEquals(0L, saved.getClickCount());
        assertEquals("http://localhost:8080/" + code, response.shortUrl());
        assertNotNull(Instant.parse(response.createdAt()));

        when(urlRepository.findByShortCode(code)).thenReturn(Optional.of(saved));
        when(urlRepository.incrementClickCount(code)).thenReturn(1);
        assertEquals(originalUrl, service.redirectToOriginal(code));
        verify(urlRepository).incrementClickCount(code);
    }

    @Test
    void shortenUrlWithCustomAliasUsesAliasAsCode() {
        String originalUrl = "https://example.com/custom";
        ArgumentCaptor<UrlEntity> captor = ArgumentCaptor.forClass(UrlEntity.class);

        ShortUrlService.ShortUrlResponse response = service.shortenUrl(originalUrl, "  myalias  ");

        verify(urlRepository).saveAndFlush(captor.capture());
        UrlEntity saved = captor.getValue();
        assertEquals("myalias", response.shortCode());
        assertEquals("http://localhost:8080/myalias", response.shortUrl());
        assertEquals("myalias", saved.getShortCode());
        assertEquals("myalias", saved.getCustomAlias());
        assertEquals(originalUrl, saved.getOriginalUrl());
    }

    @Test
    void shortenUrlWithBlankAliasFallsBackToGeneratedCode() {
        ArgumentCaptor<UrlEntity> captor = ArgumentCaptor.forClass(UrlEntity.class);

        ShortUrlService.ShortUrlResponse response = service.shortenUrl("https://example.com", "   ");

        verify(urlRepository).saveAndFlush(captor.capture());
        UrlEntity saved = captor.getValue();
        assertEquals(6, response.shortCode().length());
        assertEquals(response.shortCode(), saved.getShortCode());
        assertNull(saved.getCustomAlias());
    }

    @Test
    void shortenUrlThrowsDuplicateAliasWhenConstraintViolationOccurs() {
        doThrow(new DataIntegrityViolationException("duplicate key"))
                .when(urlRepository).saveAndFlush(any(UrlEntity.class));

        ShortUrlService.DuplicateAliasException ex = assertThrows(
                ShortUrlService.DuplicateAliasException.class,
                () -> service.shortenUrl("https://example.com", "myalias"));

        assertEquals("myalias", ex.getAlias());
        assertTrue(ex.getMessage().contains("duplicate_alias"));
    }

    @Test
    void shortenUrlRetriesWhenGeneratedCodeCollides() {
        when(urlRepository.saveAndFlush(any(UrlEntity.class)))
                .thenThrow(new DataIntegrityViolationException("collision"))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShortUrlService.ShortUrlResponse response = service.shortenUrl("https://example.com");

        assertNotNull(response.shortCode());
        verify(urlRepository, times(2)).saveAndFlush(any(UrlEntity.class));
    }

    @Test
    void shortenUrlFailsAfterFiveGeneratedCodeCollisions() {
        when(urlRepository.saveAndFlush(any(UrlEntity.class)))
                .thenThrow(new DataIntegrityViolationException("collision"));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> service.shortenUrl("https://example.com"));

        assertEquals("Could not generate a unique short code", ex.getMessage());
        verify(urlRepository, times(5)).saveAndFlush(any(UrlEntity.class));
    }

    @Test
    void shortenUrlRejectsInvalidUrlBeforeTouchingRepository() {
        assertThrows(IllegalArgumentException.class,
                () -> service.shortenUrl("javascript:alert(1)"));
        assertThrows(IllegalArgumentException.class,
                () -> service.shortenUrl("javascript:alert(1)", "alias"));
        verifyNoInteractions(urlRepository);
    }

    @Test
    void redirectToOriginalIncrementsClickCountAndReturnsOriginalUrl() {
        UrlEntity entity = new UrlEntity("https://example.com/target", "abc123", null);
        when(urlRepository.findByShortCode("abc123")).thenReturn(Optional.of(entity));
        when(urlRepository.incrementClickCount("abc123")).thenReturn(1);

        String originalUrl = service.redirectToOriginal("abc123");

        assertEquals("https://example.com/target", originalUrl);
        InOrder order = inOrder(urlRepository);
        order.verify(urlRepository).findByShortCode("abc123");
        order.verify(urlRepository).incrementClickCount("abc123");
    }

    @Test
    void redirectToOriginalThrowsWhenCodeNotFound() {
        when(urlRepository.findByShortCode("missing")).thenReturn(Optional.empty());

        ShortUrlService.ShortNotFoundException ex = assertThrows(
                ShortUrlService.ShortNotFoundException.class,
                () -> service.redirectToOriginal("missing"));

        assertEquals("missing", ex.getShortCode());
        assertTrue(ex.getMessage().contains("short_not_found"));
        verify(urlRepository, never()).incrementClickCount(anyString());
    }

    @Test
    void redirectToOriginalThrowsWhenIncrementUpdatesNoRow() {
        UrlEntity entity = new UrlEntity("https://example.com/target", "abc123", null);
        when(urlRepository.findByShortCode("abc123")).thenReturn(Optional.of(entity));
        when(urlRepository.incrementClickCount("abc123")).thenReturn(0);

        ShortUrlService.ShortNotFoundException ex = assertThrows(
                ShortUrlService.ShortNotFoundException.class,
                () -> service.redirectToOriginal("abc123"));

        assertEquals("abc123", ex.getShortCode());
    }

    @Test
    void getStatsReturnsClickCountAndCreatedAt() {
        UrlEntity entity = new UrlEntity("https://example.com", "abc123", null);
        entity.setClickCount(42L);
        entity.setCreatedAt(LocalDateTime.of(2025, 1, 1, 12, 0, 0));
        when(urlRepository.findByShortCode("abc123")).thenReturn(Optional.of(entity));

        UrlStatsDto stats = service.getStats("abc123");

        assertEquals(42L, stats.clickCount());
        assertEquals("2025-01-01T12:00:00Z", stats.createdAt());
    }

    @Test
    void getStatsThrowsWhenCodeNotFound() {
        when(urlRepository.findByShortCode("missing")).thenReturn(Optional.empty());

        ShortUrlService.ShortNotFoundException ex = assertThrows(
                ShortUrlService.ShortNotFoundException.class,
                () -> service.getStats("missing"));

        assertEquals("missing", ex.getShortCode());
    }

    @Test
    void deleteUrlDeletesExistingEntity() {
        UrlEntity entity = new UrlEntity("https://example.com", "todelete", "todelete");
        when(urlRepository.findByShortCode("todelete")).thenReturn(Optional.of(entity));

        service.deleteUrl("todelete");

        verify(urlRepository).delete(entity);
    }

    @Test
    void deleteUrlThrowsWhenCodeNotFound() {
        when(urlRepository.findByShortCode("missing")).thenReturn(Optional.empty());

        ShortUrlService.ShortNotFoundException ex = assertThrows(
                ShortUrlService.ShortNotFoundException.class,
                () -> service.deleteUrl("missing"));

        assertEquals("missing", ex.getShortCode());
        verify(urlRepository, never()).delete(any());
    }

    @Test
    void getAllUrlsMapsEntitiesToSummaries() {
        UrlEntity first = new UrlEntity("https://example.com/one", "one123", null);
        first.setClickCount(7L);
        first.setCreatedAt(LocalDateTime.of(2025, 3, 15, 10, 23, 45));
        UrlEntity second = new UrlEntity("https://example.com/two", "two456", "two");
        second.setClickCount(0L);
        second.setCreatedAt(LocalDateTime.of(2025, 3, 16, 0, 0, 0));
        when(urlRepository.findAll()).thenReturn(List.of(first, second));

        List<UrlSummaryDto> urls = service.getAllUrls();

        assertEquals(2, urls.size());
        UrlSummaryDto firstDto = urls.get(0);
        assertEquals("one123", firstDto.shortCode());
        assertEquals("https://example.com/one", firstDto.originalUrl());
        assertEquals(7L, firstDto.clickCount());
        assertEquals("2025-03-15T10:23:45Z", firstDto.createdAt());
        UrlSummaryDto secondDto = urls.get(1);
        assertEquals("two456", secondDto.shortCode());
        assertEquals("https://example.com/two", secondDto.originalUrl());
        assertEquals(0L, secondDto.clickCount());
        assertEquals("2025-03-16T00:00:00Z", secondDto.createdAt());
    }

    @Test
    void getAllUrlsReturnsEmptyListWhenNoUrlsExist() {
        when(urlRepository.findAll()).thenReturn(List.of());

        List<UrlSummaryDto> urls = service.getAllUrls();

        assertTrue(urls.isEmpty());
    }

    @Test
    void exceptionConstructorsExposeDetails() {
        ShortUrlService.ShortNotFoundException notFound = new ShortUrlService.ShortNotFoundException("abc");
        assertEquals("short_not_found: abc", notFound.getMessage());
        assertFalse(notFound.getShortCode().isEmpty());

        ShortUrlService.DuplicateAliasException duplicate = new ShortUrlService.DuplicateAliasException("alias");
        assertEquals("duplicate_alias: alias", duplicate.getMessage());
        assertEquals("alias", duplicate.getAlias());
    }
}
