package com.example.repassshop.identity.repository;

import com.example.repassshop.identity.domain.ContactVerificationEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactVerificationRepository extends JpaRepository<ContactVerificationEntity, String> {
    Optional<ContactVerificationEntity> findTopByUserIdAndContactTypeAndVerifiedAtIsNullOrderByExpiresAtDesc(String userId, String contactType);
}
