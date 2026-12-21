package io.github.nd170504.codegraph;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Component;

@Component
@Profile("db-check")
public class Neo4jConnectionCheck implements CommandLineRunner {

    private final Neo4jClient neo4jClient;

    public Neo4jConnectionCheck(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    @Override
    public void run(String... args) throws Exception {
        String message = neo4jClient
                .query("RETURN 'Neo4j connected' AS message")
                .fetchAs(String.class)
                .one()
                .orElseThrow();
        System.out.println(message);
    }
}
