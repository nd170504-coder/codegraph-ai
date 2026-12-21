package io.github.nd170504.codegraph.repository;

import io.github.nd170504.codegraph.entity.AnalysisRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnalysisRunRepository extends JpaRepository<AnalysisRun, String> {
}
