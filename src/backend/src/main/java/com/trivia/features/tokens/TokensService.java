package com.trivia.features.tokens;

import com.trivia.core.exceptions.BadRequestException;
import com.trivia.core.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class TokensService {

    /**
     * Tokens not used within this window (6 hours) are considered expired.
     * Matches Open Trivia DB's inactivity timeout behaviour.
     */
    private static final long EXPIRY_SECONDS = 6 * 3600L;

    private final TokensRepository tokensRepository;

    public TokensService(TokensRepository tokensRepository) {
        this.tokensRepository = tokensRepository;
    }

    /**
     * Generates a new session token, persists it with an empty served-IDs list,
     * and returns the token string.
     * Passive pruning of expired tokens runs before every write.
     */
    @Transactional
    public String requestToken() {
        pruneExpired();

        long now = Instant.now().getEpochSecond();
        SessionToken sessionToken = new SessionToken();
        sessionToken.setToken(UUID.randomUUID().toString());
        sessionToken.setServedIds("[]");
        sessionToken.setCreatedAt(now);
        sessionToken.setLastUsed(now);

        return tokensRepository.save(sessionToken).getToken();
    }

    /**
     * Resets an existing token: clears its served-IDs list and updates
     * {@code lastUsed} to now so the expiry window restarts.
     * Passive pruning of expired tokens runs before every write.
     *
     * @throws ResourceNotFoundException if {@code tokenValue} does not exist in DB
     */
    @Transactional
    public String resetToken(String tokenValue) {
        pruneExpired();

        SessionToken sessionToken = tokensRepository.findById(tokenValue)
                .orElseThrow(() -> new ResourceNotFoundException("Token not found: " + tokenValue));

        sessionToken.setServedIds("[]");
        sessionToken.setLastUsed(Instant.now().getEpochSecond());

        return tokensRepository.save(sessionToken).getToken();
    }

    /**
     * Looks up a token without modifying it. Used by QuestionsService (T07)
     * to read the served-IDs list before building a question query.
     *
     * @throws BadRequestException if {@code tokenValue} is not found (token unknown or expired)
     */
    public SessionToken getToken(String tokenValue) {
        return tokensRepository.findById(tokenValue)
                .orElseThrow(() -> new BadRequestException("Token not found or expired: " + tokenValue));
    }

    /**
     * Updates served IDs and last-used timestamp after questions have been served.
     * Called by QuestionsService (T07) to track which IDs were already sent.
     */
    @Transactional
    public void updateServedIds(String tokenValue, String newServedIdsJson) {
        SessionToken sessionToken = tokensRepository.findById(tokenValue)
                .orElseThrow(() -> new BadRequestException("Token not found or expired: " + tokenValue));

        sessionToken.setServedIds(newServedIdsJson);
        sessionToken.setLastUsed(Instant.now().getEpochSecond());
        tokensRepository.save(sessionToken);
    }

    // --- private helpers ---

    private void pruneExpired() {
        long threshold = Instant.now().getEpochSecond() - EXPIRY_SECONDS;
        tokensRepository.deleteExpiredTokens(threshold);
    }
}
