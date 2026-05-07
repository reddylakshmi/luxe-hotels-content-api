package com.luxe.contentapi.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.luxe.contentapi.dto.Dtos.*;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Loads the content domain from JSON resource files under
 * {@code classpath:seed/}. Files are read once at startup into immutable
 * in-memory maps; reads are then served from those maps.
 *
 * <p>To migrate to a real datastore: replace this class with a JDBC / JPA /
 * Mongo / etc. implementation of {@link ContentRepository}. The seed JSON
 * files are a convenient first input for that migration — load them as the
 * initial dataset.
 */
@Component
public class JsonResourceContentRepository implements ContentRepository {

    private static final Logger LOG = LoggerFactory.getLogger(JsonResourceContentRepository.class);

    private final ObjectMapper mapper;
    private Map<String, ArticleDto> articles = Map.of();
    private Map<String, InspirationDto> inspirations = Map.of();
    private Map<String, DealSpotlightDto> spotlights = Map.of();
    private Map<String, CollectionDto> collections = Map.of();
    private BrandStoryDto brandStory;

    public JsonResourceContentRepository(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @PostConstruct
    public void loadSeed() throws IOException {
        articles = indexById(loadList("seed/articles.json", new TypeReference<>() {}), ArticleDto::id);
        inspirations = indexById(loadList("seed/inspirations.json", new TypeReference<>() {}), InspirationDto::id);
        spotlights = indexById(loadList("seed/spotlights.json", new TypeReference<>() {}), DealSpotlightDto::id);
        collections = indexById(loadList("seed/collections.json", new TypeReference<>() {}), CollectionDto::id);
        brandStory = loadOne("seed/brand-story.json", BrandStoryDto.class);
        LOG.info("Loaded content seed: {} articles, {} inspirations, {} spotlights, {} collections, brandStory={}",
                articles.size(), inspirations.size(), spotlights.size(), collections.size(),
                brandStory != null ? brandStory.id() : "none");
    }

    private <T> List<T> loadList(String path, TypeReference<List<T>> type) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return mapper.readValue(in, type);
        }
    }

    private <T> T loadOne(String path, Class<T> type) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return mapper.readValue(in, type);
        }
    }

    private static <T> Map<String, T> indexById(List<T> items, java.util.function.Function<T, String> idOf) {
        Map<String, T> out = new LinkedHashMap<>();
        for (T item : items) out.put(idOf.apply(item), item);
        return Map.copyOf(out);
    }

    @Override public List<ArticleDto> findAllArticles() { return List.copyOf(articles.values()); }
    @Override public Optional<ArticleDto> findArticleById(String id) { return Optional.ofNullable(articles.get(id)); }

    @Override public List<InspirationDto> findAllInspirations() { return List.copyOf(inspirations.values()); }
    @Override public Optional<InspirationDto> findInspirationById(String id) { return Optional.ofNullable(inspirations.get(id)); }

    @Override public List<DealSpotlightDto> findAllSpotlights() { return List.copyOf(spotlights.values()); }
    @Override public Optional<DealSpotlightDto> findSpotlightById(String id) { return Optional.ofNullable(spotlights.get(id)); }

    @Override public List<CollectionDto> findAllCollections() { return List.copyOf(collections.values()); }
    @Override
    public Optional<CollectionDto> findCollectionBySlug(String slug) {
        return collections.values().stream().filter(c -> c.slug().equals(slug)).findFirst();
    }

    @Override public BrandStoryDto getBrandStory() { return brandStory; }
}
