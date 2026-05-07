package com.luxe.contentapi;

import com.luxe.contentapi.dto.Dtos.*;
import com.luxe.contentapi.repository.ContentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the full backend (random port) and exercises every REST endpoint
 * against the JSON-seeded repository. The seed file count assertions are
 * brittle on purpose — they catch silent shrinking of seed data.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContentApiIntegrationTest {

    @LocalServerPort int port;
    @Autowired TestRestTemplate http;
    @Autowired ContentRepository repo;

    private String url(String path) { return "http://localhost:" + port + path; }

    // ── Repository-level: seed loaded ────────────────────────────────────────

    @Test
    void seed_loads_expected_counts() {
        assertThat(repo.findAllArticles()).hasSize(16);
        assertThat(repo.findAllInspirations()).hasSize(11);
        assertThat(repo.findAllSpotlights()).hasSize(8);
        assertThat(repo.findAllCollections()).hasSize(5);
        assertThat(repo.getBrandStory()).isNotNull();
        assertThat(repo.getBrandStory().pillars()).hasSize(3);
    }

    // ── Articles ─────────────────────────────────────────────────────────────

    @Test
    void articles_no_filters_returns_published_sorted_desc() {
        List<ArticleDto> body = http.exchange(url("/api/content/articles"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<ArticleDto>>() {}).getBody();
        // 15 published — art-016 is DRAFT and excluded
        assertThat(body).isNotNull().hasSize(15);
        assertThat(body).allSatisfy(a -> assertThat(a.status()).isEqualTo("PUBLISHED"));
        // newest first
        assertThat(body.get(0).publishedAt()).isAfterOrEqualTo(body.get(1).publishedAt());
    }

    @Test
    void articles_filter_by_category() {
        List<ArticleDto> body = http.exchange(url("/api/content/articles?category=DESTINATION"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<ArticleDto>>() {}).getBody();
        assertThat(body).isNotEmpty();
        assertThat(body).allSatisfy(a -> assertThat(a.category()).isEqualTo("DESTINATION"));
    }

    @Test
    void articles_filter_by_tag_and_hotel() {
        List<ArticleDto> body = http.exchange(url("/api/content/articles?tag=Wellness"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<ArticleDto>>() {}).getBody();
        assertThat(body).extracting(ArticleDto::id).contains("art-003");

        body = http.exchange(url("/api/content/articles?hotelId=prop-tokyo-001"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<ArticleDto>>() {}).getBody();
        assertThat(body).extracting(ArticleDto::id).contains("art-002", "art-003");
    }

    @Test
    void featured_articles_respects_limit() {
        List<ArticleDto> body = http.exchange(url("/api/content/articles/featured?limit=2"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<ArticleDto>>() {}).getBody();
        assertThat(body).hasSize(2);
    }

    @Test
    void article_by_id_returns_known_article() {
        ResponseEntity<ArticleDto> resp = http.getForEntity(url("/api/content/articles/art-001"), ArticleDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().slug()).isEqualTo("paris-by-night");
        // localized titles preserved
        assertThat(resp.getBody().title()).extracting(LocaleText::locale)
                .contains("en", "fr", "es");
    }

    @Test
    void article_by_id_unknown_returns_404() {
        ResponseEntity<String> resp = http.getForEntity(url("/api/content/articles/art-not-real"), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void article_by_slug_known_and_unknown() {
        ResponseEntity<ArticleDto> ok = http.getForEntity(
                url("/api/content/articles/by-slug/manhattan-after-broadway"), ArticleDto.class);
        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().id()).isEqualTo("art-006");

        ResponseEntity<String> nf = http.getForEntity(
                url("/api/content/articles/by-slug/does-not-exist"), String.class);
        assertThat(nf.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void articles_by_ids_returns_only_known_in_request_order() {
        List<ArticleDto> body = http.exchange(url("/api/content/articles/by-ids"),
                HttpMethod.POST,
                new HttpEntity<>(List.of("art-002", "art-not-real", "art-005")),
                new ParameterizedTypeReference<List<ArticleDto>>() {}).getBody();
        assertThat(body).extracting(ArticleDto::id).containsExactly("art-002", "art-005");
    }

    // ── Inspirations ─────────────────────────────────────────────────────────

    @Test
    void inspirations_filter_by_destination_case_insensitive() {
        List<InspirationDto> body = http.exchange(url("/api/content/inspirations?destination=tokyo"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<InspirationDto>>() {}).getBody();
        // ins-002 (spring) + ins-008 (fall) for Tokyo
        assertThat(body).hasSize(2);
        assertThat(body).allSatisfy(i -> assertThat(i.destination()).isEqualTo("Tokyo"));
    }

    @Test
    void inspirations_filter_by_season() {
        List<InspirationDto> body = http.exchange(url("/api/content/inspirations?season=SPRING"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<InspirationDto>>() {}).getBody();
        // ins-001 (Paris), ins-002 (Tokyo)
        assertThat(body).hasSize(2);
    }

    @Test
    void inspirations_by_ids() {
        List<InspirationDto> body = http.exchange(url("/api/content/inspirations/by-ids"),
                HttpMethod.POST,
                new HttpEntity<>(List.of("ins-003", "ins-005")),
                new ParameterizedTypeReference<List<InspirationDto>>() {}).getBody();
        assertThat(body).extracting(InspirationDto::id).containsExactly("ins-003", "ins-005");
    }

    // ── Brand story ──────────────────────────────────────────────────────────

    @Test
    void brand_story_has_three_pillars_with_localized_titles() {
        BrandStoryDto body = http.getForObject(url("/api/content/brand-story"), BrandStoryDto.class);
        assertThat(body.id()).isEqualTo("brand-story-001");
        assertThat(body.pillars()).hasSize(3);
        // CRAFT pillar localized in 3 languages
        BrandPillarDto craft = body.pillars().stream()
                .filter(p -> "CRAFT".equals(p.code())).findFirst().orElseThrow();
        assertThat(craft.title()).extracting(LocaleText::locale).contains("en", "fr", "es");
    }

    // ── Deal spotlights ──────────────────────────────────────────────────────

    @Test
    void active_spotlights_excludes_future_drafts() {
        List<DealSpotlightDto> body = http.exchange(url("/api/content/deal-spotlights?active=true"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<DealSpotlightDto>>() {}).getBody();
        // dl-003 is DRAFT and validFrom=2027 → excluded
        assertThat(body).extracting(DealSpotlightDto::id).doesNotContain("dl-003");
        assertThat(body).extracting(DealSpotlightDto::status).containsOnly("PUBLISHED");
    }

    @Test
    void inactive_spotlights_includes_drafts() {
        List<DealSpotlightDto> body = http.exchange(url("/api/content/deal-spotlights?active=false"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<DealSpotlightDto>>() {}).getBody();
        assertThat(body).extracting(DealSpotlightDto::id).contains("dl-003");
    }

    @Test
    void spotlights_by_ids() {
        List<DealSpotlightDto> body = http.exchange(url("/api/content/spotlights/by-ids"),
                HttpMethod.POST,
                new HttpEntity<>(List.of("dl-001", "dl-004")),
                new ParameterizedTypeReference<List<DealSpotlightDto>>() {}).getBody();
        assertThat(body).extracting(DealSpotlightDto::slug)
                .containsExactly("spring-suites", "summer-sojourn");
    }

    // ── Collections ──────────────────────────────────────────────────────────

    @Test
    void collection_by_slug_known() {
        ResponseEntity<CollectionDto> resp = http.getForEntity(
                url("/api/content/collections/by-slug/wellness-collection"), CollectionDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().articleIds()).contains("art-003");
        assertThat(resp.getBody().spotlightIds()).contains("dl-003");
    }

    @Test
    void collection_by_slug_unknown_returns_404() {
        ResponseEntity<String> resp = http.getForEntity(
                url("/api/content/collections/by-slug/not-real"), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
