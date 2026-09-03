package com.nexerp.search.web;

import java.util.UUID;

public record SearchResultResponse(String type, UUID id, String label, String sublabel, String url) {
}
