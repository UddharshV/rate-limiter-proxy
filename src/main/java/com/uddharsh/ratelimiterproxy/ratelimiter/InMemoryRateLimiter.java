package com.uddharsh.ratelimiterproxy.ratelimiter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryRateLimiter implements RateLimiter {

    private final int maxRequests;
    private final int windowSizeSeconds;
    //Integer Conversion - Duration.ofSeconds(windowSizeSeconds) can be used inside isAllowed when required.
    private final ConcurrentHashMap<String, Deque<Instant>> clientRequests = new ConcurrentHashMap<>();
    //Not a constructor parameter - Spring does not have a ConcurrentHashMap bean to inject - should be initialized inline
    public InMemoryRateLimiter(@Value("${ratelimiter.inmemory.max-requests}") int maxRequests, @Value("${ratelimiter.inmemory.window-size-seconds}") int windowSizeSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeSeconds = windowSizeSeconds;
    }

    void recordRequestAt(String clientId, Instant timestamp) {
        clientRequests.computeIfAbsent(clientId, k -> new ArrayDeque<>()).addLast(timestamp);
    }
    //Adding a package-private method that lets us insert a timestamp directly into a client's dequeue - only used in tests

    @Override
    public synchronized boolean isAllowed(String clientId) {
        /*
        1. A client under limit should be allowed
        2. A client at exactly the limit should be blocked
        3. A client whose old requests have expired should be allowed again
         */
        /*
        1. Get or create queue for this clientId
        2. Remove all timestamps older than now - windowSizeSeconds
        3. Check if the remaining count is at or over maxRequests
        4. If allowed - add current timestamp and return true. If not - return false
         */

        //1. Get or create queue for this clientId
        Deque<Instant> timestamps = clientRequests.computeIfAbsent(clientId, k -> new ArrayDeque<>());
        //From the clientRequests map, get the queue for this clientId
        /*
        The computeIfAbsent(key, mappingFunction) on a Map means:
        If there's already a value for this key, return it
        If not, call the mappingFunction to create a value, store it in the map under this key, and return that.

        Similar to:
        Deque<Instant> timestamps = clientRequests.get(clientId);
        if(timestamps == null){
            timestamps = new ArrayDeque<>();
            clientRequests.put(clientId, timestamps);
        }
         */

        //2. Remove all timestamps older than now - windowSizeSeconds

        //We need a cutoff time: anything before this point is too old.
        //For a sliding window of windowSizeSeconds: cutoff = now - windowSizeSeconds
        //now given by Instant.now()

        Instant now = Instant.now();
        Duration window = Duration.ofSeconds(windowSizeSeconds);
        Instant cutoff = now.minus(window);

        /*For the client's queue:
            - While the oldest timestamp in the queue is before cutoff, remove it
            //Oldest timestamp given by queue.peekFirst()
            //Remove the oldest timestamp by queue.pollFirst()
            - Stop when:
                -> The queue is empty, or
                -> The oldest timestamp is within the window
         */

        while(!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)){
            timestamps.pollFirst();
        }

        /*
        We use timestamps.isEmpty() as the deque can have 0 elements: no requests yet, or old requests removed
        In that case, calling peekFirst() would return null
        In this design, timestamps is guaranteed to never be null, so checking timestamps!=null does not add any safety
         */

        //3. Check if remaining count is at or over maxRequests
        if(timestamps.size() >= maxRequests)
            return false;
        //4. If allowed, add current timestamp to the deque and return true
        timestamps.addLast(now);
        return true;
    }
}
