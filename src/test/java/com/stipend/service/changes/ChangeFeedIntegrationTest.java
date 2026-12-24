package com.stipend.service.changes;

import com.stipend.service.Enum.StipendStatus;
import com.stipend.service.Model.MonthlyStipend;
import com.stipend.service.Repository.MonthlyStipendRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Not transactional, so that commits and rollbacks really happen. */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({ChangeFeed.class, ChangeFeedListener.class})
class ChangeFeedIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Autowired private ChangeFeed feed;
    @Autowired private MonthlyStipendRepository stipends;
    @Autowired private PlatformTransactionManager transactionManager;

    @Test
    void countsAnInsertAnUpdateAndADeleteOnceCommitted() {
        long before = feed.version(ChangeTopic.STIPENDS);
        long policies = feed.version(ChangeTopic.POLICIES);

        MonthlyStipend saved = stipends.save(stipend());
        assertThat(feed.version(ChangeTopic.STIPENDS)).isEqualTo(before + 1);

        saved.setStatus(StipendStatus.APPROVED);
        stipends.save(saved);
        assertThat(feed.version(ChangeTopic.STIPENDS)).isEqualTo(before + 2);

        stipends.deleteById(saved.getId());
        assertThat(feed.version(ChangeTopic.STIPENDS)).isEqualTo(before + 3);
        assertThat(feed.version(ChangeTopic.POLICIES)).isEqualTo(policies);
    }

    @Test
    void saysNothingBeforeTheCommitOrAfterARollback() {
        long before = feed.version(ChangeTopic.STIPENDS);

        new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
            stipends.saveAndFlush(stipend());
            assertThat(feed.version(ChangeTopic.STIPENDS)).isEqualTo(before);
            transaction.setRollbackOnly();
        });

        assertThat(feed.version(ChangeTopic.STIPENDS)).isEqualTo(before);
    }

    private static MonthlyStipend stipend() {
        return MonthlyStipend.builder().studentId(UUID.randomUUID()).cohortId(UUID.randomUUID())
                .stipendYear(2026).stipendMonth(12).status(StipendStatus.CALCULATED).build();
    }
}
