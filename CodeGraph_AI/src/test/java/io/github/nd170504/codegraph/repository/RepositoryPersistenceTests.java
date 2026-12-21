package io.github.nd170504.codegraph.repository;

import io.github.nd170504.codegraph.entity.*;
import io.github.nd170504.codegraph.entity.Repository;
import io.github.nd170504.codegraph.enums.MessageRole;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryPersistenceTests {
    @Test
    void ownerQueriesAndCascadeDeletionWorkAgainstRealForeignKeys() {
        try (var context = new AnnotationConfigApplicationContext(TestConfig.class)) {
            var factory = context.getBean(EntityManagerFactory.class);
            EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory);
            var transactions = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
            var repositories = context.getBean(RepositoryRepository.class);
            String[] ids = transactions.execute(status -> {
                User owner = User.builder().email("owner@example.com").enabled(true).build();
                User other = User.builder().email("other@example.com").enabled(true).build();
                em.persist(owner);
                em.persist(other);
                Repository repo = Repository.builder().user(owner).name("Project").build();
                Repository untouched = Repository.builder().user(other).name("Other project").build();
                em.persist(repo);
                em.persist(untouched);
                AnalysisRun analysis = AnalysisRun.builder().repository(repo).build();
                em.persist(analysis);
                ChatSession chat = ChatSession.builder().user(owner).analysisRun(analysis).build();
                em.persist(chat);
                ChatMessage message = ChatMessage.builder().session(chat).sequenceNumber(1)
                        .role(MessageRole.USER).content("Explain this project").build();
                em.persist(message);
                em.persist(MessageReference.builder().message(message).filePath("Main.java").build());
                em.flush();
                return new String[]{owner.getId(), other.getId(), repo.getId(), untouched.getId()};
            });
            assertNotNull(ids);
            assertTrue(repositories.findByIdAndUser_Id(ids[2], ids[0]).isPresent());
            assertTrue(repositories.findByIdAndUser_Id(ids[2], ids[1]).isEmpty());
            var page = repositories.findAllByUser_Id(ids[0], PageRequest.of(0, 20));
            assertEquals(1, page.getTotalElements());
            assertEquals(ids[2], page.getContent().getFirst().getId());

            // Reload in a separate persistence context to exercise actual lazy cascade loading.
            transactions.executeWithoutResult(status -> {
                repositories.delete(repositories.findByIdAndUser_Id(ids[2], ids[0]).orElseThrow());
                repositories.flush();
            });
            assertFalse(repositories.existsById(ids[2]));
            assertTrue(repositories.existsById(ids[3]));
            transactions.executeWithoutResult(status -> {
                for (String entity : new String[]{"AnalysisRun", "ChatSession", "ChatMessage", "MessageReference"}) {
                    assertEquals(0L, em.createQuery("select count(e) from " + entity + " e", Long.class)
                            .getSingleResult());
                }
                assertEquals(2L, em.createQuery("select count(u) from User u", Long.class).getSingleResult());
            });
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableJpaRepositories(basePackageClasses = RepositoryRepository.class)
    static class TestConfig {
        @Bean
        DataSource dataSource() {
            return new DriverManagerDataSource(
                    "jdbc:h2:mem:repository-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setPackagesToScan("io.github.nd170504.codegraph.entity");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
    }
}
