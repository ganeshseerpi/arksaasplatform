package com.ark.api.common;

import com.ark.domain.common.InvalidInputException;
import com.ark.domain.common.SortBO;
import com.ark.domain.common.SortDirection;

import java.util.Locale;
import java.util.Map;

/** Parses the {@code sort=<field>,<asc|desc>} query parameter. */
public final class SortApiMapper {

    private SortApiMapper() {
    }

    /**
     * @param sort          raw parameter, e.g. "createdTime,desc"; null or blank means "use the default"
     * @param allowedFields API field name → domain sort field
     * @param defaultSort   used when {@code sort} is absent
     * @throws InvalidInputException for an unknown field or direction (→ 400)
     */
    public static <F extends Enum<F>> SortBO<F> toSort(String sort, Map<String, F> allowedFields, SortBO<F> defaultSort) {
        if (sort == null || sort.isBlank()) {
            return defaultSort;
        }
        String[] parts = sort.split(",", -1);
        if (parts.length > 2) {
            throw new InvalidInputException("sort must be '<field>' or '<field>,<asc|desc>'");
        }
        F field = allowedFields.get(parts[0].strip());
        if (field == null) {
            throw new InvalidInputException("Cannot sort by '" + parts[0].strip() + "'. Allowed: "
                    + String.join(", ", allowedFields.keySet()));
        }
        SortDirection direction = SortDirection.ASC;
        if (parts.length == 2) {
            direction = switch (parts[1].strip().toLowerCase(Locale.ROOT)) {
                case "asc" -> SortDirection.ASC;
                case "desc" -> SortDirection.DESC;
                default -> throw new InvalidInputException("Sort direction must be 'asc' or 'desc'");
            };
        }
        return new SortBO<>(field, direction);
    }
}
