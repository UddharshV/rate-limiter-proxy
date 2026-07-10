package com.uddharsh.ratelimiterproxy.ratelimiter;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class InMemoryRateLimiterTest {

    //1. New client, first request should be allowed
    @Test
    public void newClientFirstRequestShouldBeAllowed(){
        //Arrange:
        InMemoryRateLimiter rateLimiter = new InMemoryRateLimiter(5,60);
        String clientId = "client-01";

        //Act
        boolean allowed = rateLimiter.isAllowed(clientId);

        //Assert
        assertTrue(allowed);
    }

    //2. Client under the limit should be allowed
    @Test
    public void clientUnderLimitShouldBeAllowed(){
        //Arrange
        InMemoryRateLimiter rateLimiter = new InMemoryRateLimiter(5,60);
        String clientId = "client-01";

        Instant now = Instant.now();
        //3 requests within the last 60 seconds
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(10));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(5));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(1));

        //Act
        boolean allowed = rateLimiter.isAllowed(clientId);

        //Assert
        assertTrue(allowed);
    }

    //3. Client at exactly the limit should be blocked
    @Test
    public void clientAtLimitShouldBeBlocked(){
        //Arrange
        InMemoryRateLimiter rateLimiter = new InMemoryRateLimiter(5,60);
        String clientId = "client-01";

        Instant now = Instant.now();
        //5 requests within the last 60 seconds
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(19));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(10));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(9));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(5));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(1));

        //Act
        boolean allowed = rateLimiter.isAllowed(clientId);

        //Assert
        assertFalse(allowed);
    }

    //4. Client whose old requests expired should be allowed again
    @Test
    public void clientWithOldRequestsExpiredShouldBeAllowedAgain(){
        //Arrange
        InMemoryRateLimiter rateLimiter = new InMemoryRateLimiter(5,60);
        String clientId = "client-01";

        Instant now = Instant.now();
        //all requests older than 60 seconds, so all will expire
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(120));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(110));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(100));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(90));
        rateLimiter.recordRequestAt(clientId, now.minusSeconds(80));

        //Act
        boolean allowed = rateLimiter.isAllowed(clientId);

        //Assert
        assertTrue(allowed);
    }

    //5. Multiple rapid requests should respect the limit
    @Test
    public void clientWithMultipleRapidRequestsShouldRespectLimit(){
        //Arrange
        InMemoryRateLimiter rateLimiter = new InMemoryRateLimiter(5,60);
        String clientId = "client-01";

        //Act and Assert:
        //Sending multiple rapid requests
        for(int i=1; i<=5; i++) {
            boolean allowed = rateLimiter.isAllowed(clientId);
            assertTrue(allowed);
        }
        //6th request should be blocked
        boolean sixthAllowed = rateLimiter.isAllowed(clientId);
        assertFalse(sixthAllowed);
    }

}
