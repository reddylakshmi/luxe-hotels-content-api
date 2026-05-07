package com.luxe.contentapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.luxe.contentapi.dto.Dtos.*;
import com.luxe.contentapi.repository.JsonResourceContentRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test for {@link JsonResourceContentRepository} — no Spring
 * context. Verifies the JSON loader builds the in-memory maps correctly
 * and the public read methods return the expected slices.
 */
class JsonResourceContentRepositoryTest {

    private static JsonResourceContentRepository repo;

    @BeforeAll
    static void loadOnce() throws IOException {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        repo = new JsonResourceContentRepository(mapper);
        repo.loadSeed();
    }

    @Test
    void load_seed_populates_all_collections() {
        assertThat(repo.findAllArticles()).isNotEmpty();
        assertThat(repo.findAllInspirations()).isNotEmpty();
        assertThat(repo.findAllSpotlights()).isNotEmpty();
        assertThat(repo.findAllCollections()).isNotEmpty();
        assertThat(repo.getBrandStory()).isNotNull();
    }

    @Test
    void findAllArticles_includes_both_published_and_draft() {
        // The repository is unfiltered; status filtering belongs to the controller.
        assertThat(repo.findAllArticles()).extracting(ArticleDto::status)
                .contains("PUBLISHED", "DRAFT");
    }

    @Test
    void findArticleById_known_returns_value() {
        Optional<ArticleDto> a = repo.findArticleById("art-001");
        assertThat(a).isPresent();
        assertThat(a.get().slug()).isEqualTo("paris-by-night");
    }

    @Test
    void findArticleById_unknown_returns_empty() {
        assertThat(repo.findArticleById("art-not-real")).isEmpty();
    }

    @Test
    void article_localized_titles_round_trip() {
        ArticleDto a = repo.findArticleById("art-001").orElseThrow();
        assertThat(a.title()).extracting(LocaleText::locale).contains("en", "fr", "es");
        // value preserved verbatim
        assertThat(a.title().get(0).value()).startsWith("Paris After Dark");
    }

    @Test
    void findInspirationById_resolves_known() {
        Optional<InspirationDto> i = repo.findInspirationById("ins-008");
        assertThat(i).isPresent();
        assertThat(i.get().destination()).isEqualTo("Tokyo");
        assertThat(i.get().bestSeason()).isEqualTo("FALL");
    }

    @Test
    void findSpotlightById_returns_dto_with_dates_parsed() {
        Optional<DealSpotlightDto> s = repo.findSpotlightById("dl-001");
        assertThat(s).isPresent();
        assertThat(s.get().validFrom()).isNotNull();
        assertThat(s.get().validTo()).isNotNull();
        assertThat(s.get().validTo()).isAfter(s.get().validFrom());
    }

    @Test
    void findCollectionBySlug_resolves_known() {
        Optional<CollectionDto> c = repo.findCollectionBySlug("romance-collection");
        assertThat(c).isPresent();
        assertThat(c.get().articleIds()).isNotEmpty();
        assertThat(c.get().spotlightIds()).isNotEmpty();
    }

    @Test
    void findCollectionBySlug_unknown_returns_empty() {
        assertThat(repo.findCollectionBySlug("does-not-exist")).isEmpty();
    }

    @Test
    void brandStory_has_three_pillars_codes_unique() {
        BrandStoryDto bs = repo.getBrandStory();
        assertThat(bs.pillars()).hasSize(3);
        assertThat(bs.pillars()).extracting(BrandPillarDto::code)
                .containsExactly("CRAFT", "PLACE", "QUIET");
    }

    @Test
    void article_dates_are_parsed_to_OffsetDateTime() {
        ArticleDto a = repo.findArticleById("art-006").orElseThrow();
        assertThat(a.publishedAt()).isNotNull();
        assertThat(a.updatedAt()).isNotNull();
        // updatedAt should be on or after publishedAt for any sane content
        assertThat(a.updatedAt()).isAfterOrEqualTo(a.publishedAt());
    }

    @Test
    void list_methods_return_immutable_copies() {
        var first = repo.findAllArticles();
        var second = repo.findAllArticles();
        // both contain the same data
        assertThat(second).hasSameSizeAs(first);
        // attempting to mutate must fail (returned list is unmodifiable)
        org.junit.jupiter.api.Assertions.assertThrows(
                UnsupportedOperationException.class,
                () -> first.removeFirst());
    }
}
