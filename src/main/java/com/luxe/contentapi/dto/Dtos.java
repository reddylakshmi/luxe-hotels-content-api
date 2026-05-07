package com.luxe.contentapi.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Wire-format DTOs (records) shared in shape with subgraph-content's REST
 * data source. Localized fields are arrays of {locale, value}. The subgraph
 * picks the requested locale (with English fallback) when mapping.
 */
public final class Dtos {
    private Dtos() {}

    public record LocaleText(String locale, String value) {}

    public record MediaAssetDto(
            String id, String url, String thumbnailUrl,
            List<LocaleText> alt, List<LocaleText> caption,
            String type, Integer width, Integer height, Integer durationSec) {}

    public record AuthorDto(String id, String name, String role,
                            List<LocaleText> bio, String avatarUrl) {}

    public record ArticleDto(
            String id, String slug, String category, String status,
            List<LocaleText> title, List<LocaleText> subtitle,
            List<LocaleText> body, List<LocaleText> excerpt,
            MediaAssetDto heroImage, List<MediaAssetDto> gallery,
            AuthorDto author, List<String> tags, List<String> relatedHotelIds,
            int readTimeMinutes,
            OffsetDateTime publishedAt, OffsetDateTime updatedAt) {}

    public record MoneyDto(String amount, String currency) {}

    public record InspirationDto(
            String id, String slug, String destination, String region, String bestSeason,
            List<LocaleText> title, List<LocaleText> story,
            MediaAssetDto heroImage, List<MediaAssetDto> gallery,
            List<List<LocaleText>> highlights, List<String> suggestedHotelIds,
            MoneyDto fromPriceUsd, int durationDays, OffsetDateTime updatedAt) {}

    public record BrandPillarDto(String code, String iconKey,
                                  List<LocaleText> title, List<LocaleText> body) {}

    public record BrandStoryDto(String id,
                                 List<LocaleText> headline, List<LocaleText> subheadline,
                                 List<LocaleText> body,
                                 List<BrandPillarDto> pillars,
                                 MediaAssetDto heroImage, String filmUrl,
                                 OffsetDateTime updatedAt) {}

    public record DealSpotlightDto(
            String id, String slug, String status,
            String promoCode, Double discountPercent,
            LocalDate validFrom, LocalDate validTo,
            List<String> applicableHotelIds, String ctaUrl,
            List<LocaleText> title, List<LocaleText> body,
            List<LocaleText> terms, List<LocaleText> cta,
            MediaAssetDto heroImage) {}

    public record CollectionDto(
            String id, String slug,
            List<LocaleText> title, List<LocaleText> description,
            MediaAssetDto heroImage,
            List<String> articleIds, List<String> inspirationIds,
            List<String> spotlightIds, OffsetDateTime updatedAt) {}
}
