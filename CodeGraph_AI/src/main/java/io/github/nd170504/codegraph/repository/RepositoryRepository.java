package io.github.nd170504.codegraph.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

@Repository
public interface RepositoryRepository extends JpaRepository<io.github.nd170504.codegraph.entity.Repository, String> {
    Page<io.github.nd170504.codegraph.entity.Repository> findAllByUser_Id(String userId, Pageable pageable);

    Optional<io.github.nd170504.codegraph.entity.Repository> findByIdAndUser_Id(String id, String userId);
}
