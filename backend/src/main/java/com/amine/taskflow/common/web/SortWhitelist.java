package com.amine.taskflow.common.web;

import com.amine.taskflow.common.exception.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** The sort parameters a list accepts, each mapped to the entity property behind it. */
public record SortWhitelist(Map<String, String> properties, Sort fallback) {

    /** Returns the same page with its sort translated, or rejects a property that is not listed. */
    public Pageable apply(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), fallback);
        }
        List<Sort.Order> orders = pageable.getSort().stream()
                .map(order -> {
                    String property = properties.get(order.getProperty());
                    if (property == null) {
                        throw ApiException.invalidField("sort", "doit porter sur " + properties.keySet());
                    }
                    return new Sort.Order(order.getDirection(), property);
                })
                .toList();
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }
}
