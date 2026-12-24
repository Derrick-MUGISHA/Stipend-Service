package com.stipend.service.changes;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Counts committed changes per topic, so an open screen can ask "has anything changed?" with one tiny
 * request and re-read only what did.
 *
 * <p>The counts live in memory and start again with the process. {@link #instance()} changes at the same
 * moment, which tells a client that its previous counts mean nothing and everything should be re-read.
 * This assumes one running instance of the service, which is how it is deployed. With several, the counts
 * would have to move to shared storage.
 */
@Component
public class ChangeFeed {

    private final String instance = UUID.randomUUID().toString();
    private final Map<ChangeTopic, AtomicLong> versions;

    public ChangeFeed() {
        Map<ChangeTopic, AtomicLong> counters = new EnumMap<>(ChangeTopic.class);
        for (ChangeTopic topic : ChangeTopic.values()) {
            counters.put(topic, new AtomicLong());
        }
        this.versions = Collections.unmodifiableMap(counters);
    }

    /** Records a committed change. Call it only once the data can be read by others. */
    public void changed(ChangeTopic topic) {
        versions.get(topic).incrementAndGet();
    }

    public String instance() {
        return instance;
    }

    public long version(ChangeTopic topic) {
        return versions.get(topic).get();
    }
}
