package com.eventticketing.event.api;

import com.eventticketing.event.model.CategoryDetails;
import com.eventticketing.event.model.EventDetails;
import com.eventticketing.event.model.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record EventRequest(
        @NotBlank @Size(max = 150) String title,
        @Size(max = 4000) String description,
        @NotNull EventType type,
        @Size(max = 200) String venue,
        @NotNull Instant startsAt,
        @Size(max = 10) List<@NotNull @Valid Category> ticketCategories) {

    public record Category(
            UUID id,
            @NotBlank @Size(max = 60) String name,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @NotNull @Pattern(regexp = "EUR") String currency,
            @NotNull @Min(1) @Max(100000) Integer capacity) {
    }

    @AssertTrue(message = "must have different names")
    public boolean isCategoryNamesUnique() {
        List<String> names = categories().stream()
                .map(Category::name)
                .filter(Objects::nonNull)
                .map(name -> name.strip().toLowerCase(Locale.ROOT))
                .toList();
        return names.stream().distinct().count() == names.size();
    }

    @AssertTrue(message = "must not repeat an identifier")
    public boolean isCategoryIdentifiersUnique() {
        List<UUID> ids = categories().stream().map(Category::id).filter(Objects::nonNull).toList();
        return ids.stream().distinct().count() == ids.size();
    }

    EventDetails details() {
        return new EventDetails(title.strip(), description, type, venue, startsAt);
    }

    List<CategoryDetails> categoryDetails() {
        return categories().stream()
                .map(category -> new CategoryDetails(category.id(), category.name().strip(), category.price(),
                        category.currency(), category.capacity()))
                .toList();
    }

    private List<Category> categories() {
        return ticketCategories == null ? List.of() : ticketCategories.stream().filter(Objects::nonNull).toList();
    }
}
