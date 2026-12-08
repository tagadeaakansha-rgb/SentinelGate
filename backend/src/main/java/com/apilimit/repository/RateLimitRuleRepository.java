package com.apilimit.repository;

import com.apilimit.domain.entity.RateLimitRule;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RateLimitRuleRepository extends JpaRepository<RateLimitRule, Long> {

    List<RateLimitRule> findByEnabledTrueOrderByPriorityAscIdAsc();

    List<RateLimitRule> findAllByOrderByPriorityAscIdAsc();

    Optional<RateLimitRule> findByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
