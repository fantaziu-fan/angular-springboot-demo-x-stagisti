package com.trivia.features.tokens;

import com.trivia.core.exceptions.BadRequestException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoint: {@code GET /api_token}
 *
 * <ul>
 *   <li>{@code ?command=request}          → generate and return a new session token</li>
 *   <li>{@code ?command=reset&token={t}}  → reset an existing token's served-IDs list</li>
 * </ul>
 *
 * No auth required — already declared {@code permitAll()} in {@code SecurityConfig}.
 */
@RestController
@RequestMapping("/api_token")
public class TokensController {

    private final TokensService tokensService;

    public TokensController(TokensService tokensService) {
        this.tokensService = tokensService;
    }

    @GetMapping
    public ResponseEntity<TokenResponse> handleToken(
            @RequestParam String command,
            @RequestParam(required = false) String token
    ) {
        return switch (command) {
            case "request" -> {
                String newToken = tokensService.requestToken();
                yield ResponseEntity.ok(TokenResponse.requested(newToken));
            }
            case "reset" -> {
                if (token == null || token.isBlank()) {
                    throw new BadRequestException("Parameter 'token' is required for command=reset");
                }
                String resetToken = tokensService.resetToken(token);
                yield ResponseEntity.ok(TokenResponse.reset(resetToken));
            }
            default -> throw new BadRequestException(
                    "Unknown command '" + command + "'. Valid values: request, reset"
            );
        };
    }
}
