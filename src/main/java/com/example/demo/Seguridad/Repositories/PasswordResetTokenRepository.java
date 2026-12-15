package com.example.demo.Seguridad.Repositories;

import com.example.demo.Seguridad.Entities.CredentialsEntity;
import com.example.demo.Seguridad.Entities.PasswordResetTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenEntity, Long> {

    Optional<PasswordResetTokenEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query("DELETE FROM PasswordResetTokenEntity t WHERE t.credentials = :credentials")
    int borrarDeCredencial(@Param("credentials") CredentialsEntity credentials);

    @Modifying
    @Query("DELETE FROM PasswordResetTokenEntity t WHERE t.expiracion < :ahora OR t.usado = true")
    int borrarVencidosOUsados(@Param("ahora") LocalDateTime ahora);
}