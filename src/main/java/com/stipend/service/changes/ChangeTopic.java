package com.stipend.service.changes;

import com.stipend.service.Model.MonthlyStipend;
import com.stipend.service.Model.StipendPolicy;
import com.stipend.service.Model.StipendRunIssue;
import com.stipend.service.Model.StipendTier;
import com.stipend.service.Model.Student;

import java.util.Locale;
import java.util.Set;

/**
 * The kinds of data a screen can be out of date about, and the entities behind each. Received attendance
 * is left out: a screen sees it only once the stipends have been recalculated from it.
 */
public enum ChangeTopic {
    STIPENDS(MonthlyStipend.class, StipendRunIssue.class, Student.class),
    POLICIES(StipendPolicy.class, StipendTier.class);

    private final Set<Class<?>> entities;

    ChangeTopic(Class<?>... entities) {
        this.entities = Set.of(entities);
    }

    /** The topic an entity belongs to, or null for bookkeeping no screen shows. */
    static ChangeTopic of(Class<?> entity) {
        for (ChangeTopic topic : values()) {
            if (topic.entities.contains(entity)) {
                return topic;
            }
        }
        return null;
    }

    String wireName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
