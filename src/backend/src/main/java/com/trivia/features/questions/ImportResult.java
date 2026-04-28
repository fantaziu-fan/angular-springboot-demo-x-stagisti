package com.trivia.features.questions;

import java.util.List;

/**
 * Summary returned by POST /admin/import.
 * Partial success is supported: failed records are counted in skipped, not rolled back.
 */
public record ImportResult(
        int imported,
        int skipped,
        List<String> errors
) {}
