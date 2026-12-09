package com.banban.ddeulgak.bookmark.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

record SaveBookmarkResponse(
    @Schema(description = "보관함 ID", example = "0193a5b2-7c4e-7d21-9f3a-2b8c4e6d1f0a") UUID id) {}
