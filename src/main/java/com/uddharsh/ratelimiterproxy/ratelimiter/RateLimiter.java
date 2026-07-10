package com.uddharsh.ratelimiterproxy.ratelimiter;

public interface RateLimiter {
    boolean isAllowed(String clientId);
}
