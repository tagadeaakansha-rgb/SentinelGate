package com.apilimit.repository;

import com.apilimit.domain.entity.ApiClient;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiClientRepository extends JpaRepository<ApiClient, Long> {

    Optional<ApiClient> findByApiKey(String apiKey);

    Optional<ApiClient> findByClientId(String clientId);

    boolean existsByClientId(String clientId);

    boolean existsByApiKey(String apiKey);

    List<ApiClient> findAllByOrderByCreatedAtDesc();
}
