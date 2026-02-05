package com.lge.winx.old.feature.user;

import com.lge.winx.old.feature.common.jwt.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final JwtUtil jwtUtil;

    // userId -> sessionId mapping for single sign-on
    private final Map<String, String> userSessions = new ConcurrentHashMap<>();

    // sessionId -> expiration time mapping (expiration timestamp)
    private final Map<String, Long> sessionExpirations = new ConcurrentHashMap<>();

    /**
     * Create a new session for user, invalidating any existing session
     * 
     * @param userId User ID
     * @return New session ID
     */
    public String createSession(String userId) {
        // Invalidate existing session if any
        String existingSessionId = userSessions.get(userId);
        if (existingSessionId != null) {
            sessionExpirations.remove(existingSessionId);
        }

        // Create new session
        String sessionId = UUID.randomUUID().toString();
        userSessions.put(userId, sessionId);
        // Set expiration time: current time + session timeout (60 minutes)
        long expirationTime = System.currentTimeMillis() + jwtUtil.getExpirationTime();
        sessionExpirations.put(sessionId, expirationTime);

        return sessionId;
    }

    /**
     * Validate if session exists and is active
     * 
     * @param userId    User ID
     * @param sessionId Session ID
     * @return true if session is valid
     */
    public boolean validateSession(String userId, String sessionId) {
        String storedSessionId = userSessions.get(userId);
        if (storedSessionId == null || !storedSessionId.equals(sessionId)) {
            return false;
        }

        // Check if session exists and is not expired
        Long expirationTime = sessionExpirations.get(sessionId);
        if (expirationTime == null) {
            return false;
        }

        // Check if session has expired
        if (System.currentTimeMillis() > expirationTime) {
            // Session expired, remove it
            removeSessionBySessionId(sessionId);
            return false;
        }

        return true;
    }

    /**
     * Remove session (logout)
     * 
     * @param userId User ID
     */
    public void removeSession(String userId) {
        String sessionId = userSessions.remove(userId);
        if (sessionId != null) {
            sessionExpirations.remove(sessionId);
        }
    }

    /**
     * Remove session by session ID
     * 
     * @param sessionId Session ID
     */
    public void removeSessionBySessionId(String sessionId) {
        sessionExpirations.remove(sessionId);
        // Find and remove user session
        userSessions.entrySet().removeIf(entry -> entry.getValue().equals(sessionId));
    }

    /**
     * Check if session exists for user
     * 
     * @param userId User ID
     * @return true if user has an active session
     */
    public boolean hasActiveSession(String userId) {
        return false;
//        return userSessions.containsKey(userId);
    }

    /**
     * Extend session expiration time
     * 
     * @param userId    User ID
     * @param sessionId Session ID
     * @return true if session was extended successfully
     */
    public boolean extendSession(String userId, String sessionId) {
        String storedSessionId = userSessions.get(userId);
        if (storedSessionId == null || !storedSessionId.equals(sessionId)) {
            return false;
        }

        // Update expiration time: extend by session timeout (60 minutes)
        if (sessionExpirations.containsKey(sessionId)) {
            long expirationTime = System.currentTimeMillis() + jwtUtil.getExpirationTime();
            sessionExpirations.put(sessionId, expirationTime);
            return true;
        }

        return false;
    }
}
