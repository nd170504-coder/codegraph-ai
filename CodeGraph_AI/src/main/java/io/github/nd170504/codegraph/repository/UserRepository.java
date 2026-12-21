package io.github.nd170504.codegraph.repository;

import io.github.nd170504.codegraph.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
}
