package com.api.framework.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * Generic wrapper for paginated list responses.
 *
 * @param <T> item type
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PagedResponse<T> {

    private List<T> content;
    private int     page;
    private int     size;
    private long    totalElements;
    private int     totalPages;
    private boolean last;
    private boolean first;
}
