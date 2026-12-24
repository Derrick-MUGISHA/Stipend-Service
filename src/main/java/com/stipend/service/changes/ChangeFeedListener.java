package com.stipend.service.changes;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PostCommitDeleteEventListener;
import org.hibernate.event.spi.PostCommitInsertEventListener;
import org.hibernate.event.spi.PostCommitUpdateEventListener;
import org.hibernate.event.spi.PostDeleteEvent;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.persister.entity.EntityPersister;
import org.springframework.stereotype.Component;

/**
 * Tells {@link ChangeFeed} about every entity written, whichever endpoint, consumer or job wrote it.
 *
 * <p>Hibernate calls these after the commit, so a client told of a change always reads the new data, and
 * a rolled-back write is never announced. Bulk ({@code @Modifying}) queries do not raise entity events:
 * today each one that a client can see runs beside an entity write of a topic that covers it. One that
 * does not must call {@link ChangeFeed#changed} itself, after its commit.
 */
@Component
public class ChangeFeedListener
        implements PostCommitInsertEventListener, PostCommitUpdateEventListener, PostCommitDeleteEventListener {

    private final transient ChangeFeed feed;

    public ChangeFeedListener(ChangeFeed feed, EntityManagerFactory entityManagerFactory) {
        this.feed = feed;
        EventListenerRegistry registry = entityManagerFactory.unwrap(SessionFactoryImplementor.class)
                .getServiceRegistry().getService(EventListenerRegistry.class);
        registry.appendListeners(EventType.POST_COMMIT_INSERT, this);
        registry.appendListeners(EventType.POST_COMMIT_UPDATE, this);
        registry.appendListeners(EventType.POST_COMMIT_DELETE, this);
    }

    @Override
    public void onPostInsert(PostInsertEvent event) {
        announce(event.getEntity());
    }

    @Override
    public void onPostUpdate(PostUpdateEvent event) {
        announce(event.getEntity());
    }

    @Override
    public void onPostDelete(PostDeleteEvent event) {
        announce(event.getEntity());
    }

    @Override
    public void onPostInsertCommitFailed(PostInsertEvent event) {
        // Rolled back: nothing changed.
    }

    @Override
    public void onPostUpdateCommitFailed(PostUpdateEvent event) {
        // Rolled back: nothing changed.
    }

    @Override
    public void onPostDeleteCommitFailed(PostDeleteEvent event) {
        // Rolled back: nothing changed.
    }

    @Override
    public boolean requiresPostCommitHandling(EntityPersister persister) {
        return ChangeTopic.of(persister.getMappedClass()) != null;
    }

    private void announce(Object entity) {
        ChangeTopic topic = ChangeTopic.of(entity.getClass());
        if (topic != null) {
            feed.changed(topic);
        }
    }
}
