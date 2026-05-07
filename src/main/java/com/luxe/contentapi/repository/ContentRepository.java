package com.luxe.contentapi.repository;

import com.luxe.contentapi.dto.Dtos.*;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for the content domain. The default implementation
 * ({@link JsonResourceContentRepository}) loads seed data from
 * {@code src/main/resources/seed/*.json} at startup. To plug in a database
 * later, write a new {@code JdbcContentRepository} or
 * {@code MongoContentRepository} that implements this interface and mark
 * it with {@code @Primary} (or replace the default bean entirely).
 */
public interface ContentRepository {

    List<ArticleDto> findAllArticles();
    Optional<ArticleDto> findArticleById(String id);

    List<InspirationDto> findAllInspirations();
    Optional<InspirationDto> findInspirationById(String id);

    List<DealSpotlightDto> findAllSpotlights();
    Optional<DealSpotlightDto> findSpotlightById(String id);

    List<CollectionDto> findAllCollections();
    Optional<CollectionDto> findCollectionBySlug(String slug);

    BrandStoryDto getBrandStory();
}
