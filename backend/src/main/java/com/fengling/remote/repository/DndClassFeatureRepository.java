package com.fengling.remote.repository;

import com.fengling.remote.entity.DndClassFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DndClassFeatureRepository extends JpaRepository<DndClassFeature, Long> {

    List<DndClassFeature> findByClassNameOrderByLevel(String className);

    List<DndClassFeature> findByClassNameAndLevel(String className, Integer level);

    List<DndClassFeature> findByClassNameAndLevelLessThanEqual(String className, Integer level);
}
