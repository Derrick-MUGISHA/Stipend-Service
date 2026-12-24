package com.stipend.service.changes;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.LinkedHashMap;
import java.util.Map;

@Schema(description = "A counter per kind of data. A counter that moved means that kind of data changed.")
public record ChangesResponse(
        @Schema(description = "Identifies this run of the service. When it changes, re-read everything.")
        String instance,
        @Schema(description = "Topic name to counter") Map<String, Long> versions) {

    static ChangesResponse of(ChangeFeed feed) {
        Map<String, Long> versions = new LinkedHashMap<>();
        for (ChangeTopic topic : ChangeTopic.values()) {
            versions.put(topic.wireName(), feed.version(topic));
        }
        return new ChangesResponse(feed.instance(), versions);
    }
}
