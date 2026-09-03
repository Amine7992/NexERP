package com.nexerp.search.web;

import com.nexerp.search.service.SearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Gated purely by authentication (like /api/v1/notifications) - SearchService
 * itself enforces per-category view permissions, since results here are
 * heterogeneous across modules.
 */
@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public List<SearchResultResponse> search(@RequestParam("q") String query) {
        return searchService.search(query);
    }
}
