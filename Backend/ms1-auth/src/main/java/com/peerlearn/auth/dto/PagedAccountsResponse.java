package com.peerlearn.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Paginated list of accounts")
public record PagedAccountsResponse(
        List<AccountResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
