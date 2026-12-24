package com.stipend.service.changes;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/changes")
@Tag(name = "Changes")
public class ChangesController {

    private final ChangeFeed feed;

    public ChangesController(ChangeFeed feed) {
        this.feed = feed;
    }

    @GetMapping
    @Operation(summary = "What has changed since you last asked (ADMIN or FINANCE)",
            description = "Counters only, never data: compare them with the previous answer and re-read the kinds "
                    + "of data whose counter moved. Reads no tables of its own, so it is cheap to ask every few seconds.")
    public ChangesResponse changes() {
        return ChangesResponse.of(feed);
    }
}
