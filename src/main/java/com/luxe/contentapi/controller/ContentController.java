package com.luxe.contentapi.controller;

import com.luxe.contentapi.dto.Dtos.*;
import com.luxe.contentapi.repository.ContentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/content")
public class ContentController {

    private final ContentRepository repo;

    public ContentController(ContentRepository repo) {
        this.repo = repo;
    }

    // ── Articles ─────────────────────────────────────────────────────────────

    @GetMapping("/articles")
    public List<ArticleDto> articles(@RequestParam(required = false) String category,
                                     @RequestParam(required = false) String tag,
                                     @RequestParam(required = false) String hotelId) {
        return repo.findAllArticles().stream()
                .filter(a -> "PUBLISHED".equals(a.status()))
                .filter(a -> category == null || a.category().equals(category))
                .filter(a -> tag == null || a.tags().contains(tag))
                .filter(a -> hotelId == null || a.relatedHotelIds().contains(hotelId))
                .sorted(Comparator.comparing(ArticleDto::publishedAt).reversed())
                .toList();
    }

    @GetMapping("/articles/featured")
    public List<ArticleDto> featuredArticles(@RequestParam(defaultValue = "10") int limit) {
        return repo.findAllArticles().stream()
                .filter(a -> "PUBLISHED".equals(a.status()))
                .sorted(Comparator.comparing(ArticleDto::publishedAt).reversed())
                .limit(limit)
                .toList();
    }

    @GetMapping("/articles/{id}")
    public ResponseEntity<ArticleDto> articleById(@PathVariable String id) {
        return repo.findArticleById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/articles/by-slug/{slug}")
    public ResponseEntity<ArticleDto> articleBySlug(@PathVariable String slug) {
        return repo.findAllArticles().stream()
                .filter(a -> a.slug().equals(slug))
                .findFirst()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/articles/by-ids")
    public List<ArticleDto> articlesByIds(@RequestBody List<String> ids) {
        return ids.stream()
                .map(repo::findArticleById)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .toList();
    }

    // ── Inspirations ─────────────────────────────────────────────────────────

    @GetMapping("/inspirations")
    public List<InspirationDto> inspirations(@RequestParam(required = false) String destination,
                                              @RequestParam(required = false) String season,
                                              @RequestParam(defaultValue = "10") int limit) {
        return repo.findAllInspirations().stream()
                .filter(i -> destination == null || i.destination().equalsIgnoreCase(destination))
                .filter(i -> season == null || i.bestSeason().equals(season))
                .limit(limit)
                .toList();
    }

    @PostMapping("/inspirations/by-ids")
    public List<InspirationDto> inspirationsByIds(@RequestBody List<String> ids) {
        return ids.stream()
                .map(repo::findInspirationById)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .toList();
    }

    // ── Brand story ──────────────────────────────────────────────────────────

    @GetMapping("/brand-story")
    public BrandStoryDto brandStory() {
        return repo.getBrandStory();
    }

    // ── Deal spotlights ──────────────────────────────────────────────────────

    @GetMapping("/deal-spotlights")
    public List<DealSpotlightDto> dealSpotlights(@RequestParam(required = false) Boolean active) {
        LocalDate today = LocalDate.now();
        return repo.findAllSpotlights().stream()
                .filter(d -> active == null || (active
                        ? "PUBLISHED".equals(d.status())
                            && !today.isBefore(d.validFrom())
                            && !today.isAfter(d.validTo())
                        : !"PUBLISHED".equals(d.status())
                            || today.isBefore(d.validFrom())
                            || today.isAfter(d.validTo())))
                .toList();
    }

    @PostMapping("/spotlights/by-ids")
    public List<DealSpotlightDto> spotlightsByIds(@RequestBody List<String> ids) {
        return ids.stream()
                .map(repo::findSpotlightById)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .toList();
    }

    // ── Collections ──────────────────────────────────────────────────────────

    @GetMapping("/collections/by-slug/{slug}")
    public ResponseEntity<CollectionDto> collectionBySlug(@PathVariable String slug) {
        return repo.findCollectionBySlug(slug)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
