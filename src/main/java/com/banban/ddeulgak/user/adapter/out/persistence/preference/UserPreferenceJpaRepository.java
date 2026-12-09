package com.banban.ddeulgak.user.adapter.out.persistence.preference;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface UserPreferenceJpaRepository extends JpaRepository<UserPreferenceJpaEntity, UUID> {}
