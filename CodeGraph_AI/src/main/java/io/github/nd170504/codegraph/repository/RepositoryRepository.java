package io.github.nd170504.codegraph.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RepositoryRepository extends JpaRepository<io.github.nd170504.codegraph.entity.Repository, String> {
}
