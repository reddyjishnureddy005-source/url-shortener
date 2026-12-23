package com.example.urlshortener.repository;

import com.example.urlshortener.model.UrlEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:urlshortener_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UrlRepositoryTest {

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void saveAndFindByShortCodeReturnsEntity() {
        UrlEntity saved = urlRepository.saveAndFlush(
                new UrlEntity("https://example.com/page", "abc123", null));

        assertNotNull(saved.getId());
        Optional<UrlEntity> found = urlRepository.findByShortCode("abc123");

        assertTrue(found.isPresent());
        assertEquals("https://example.com/page", found.get().getOriginalUrl());
        assertEquals("abc123", found.get().getShortCode());
        assertEquals(0L, found.get().getClickCount());
        assertNotNull(found.get().getCreatedAt());
    }

    @Test
    void findByShortCodeReturnsEmptyForUnknownCode() {
        assertTrue(urlRepository.findByShortCode("does-not-exist").isEmpty());
    }

    @Test
    void incrementClickCountUpdatesExistingRowAtomically() {
        urlRepository.saveAndFlush(new UrlEntity("https://example.com", "abc123", null));

        int firstUpdate = urlRepository.incrementClickCount("abc123");
        assertEquals(1, firstUpdate);
        entityManager.clear();

        UrlEntity afterFirstClick = urlRepository.findByShortCode("abc123").orElseThrow();
        assertEquals(1L, afterFirstClick.getClickCount());

        int secondUpdate = urlRepository.incrementClickCount("abc123");
        assertEquals(1, secondUpdate);
        entityManager.clear();

        UrlEntity afterSecondClick = urlRepository.findByShortCode("abc123").orElseThrow();
        assertEquals(2L, afterSecondClick.getClickCount());
    }

    @Test
    void incrementClickCountReturnsZeroForUnknownCode() {
        int updated = urlRepository.incrementClickCount("missing");

        assertEquals(0, updated);
    }

    @Test
    void duplicateShortCodeViolatesUniqueConstraint() {
        urlRepository.saveAndFlush(new UrlEntity("https://example.com/one", "dupe01", null));

        assertThrows(DataIntegrityViolationException.class, () ->
                urlRepository.saveAndFlush(new UrlEntity("https://example.com/two", "dupe01", null)));
    }

    @Test
    void duplicateCustomAliasViolatesUniqueConstraint() {
        urlRepository.saveAndFlush(new UrlEntity("https://example.com/one", "code01", "myalias"));

        assertThrows(DataIntegrityViolationException.class, () ->
                urlRepository.saveAndFlush(new UrlEntity("https://example.com/two", "code02", "myalias")));
    }
}
