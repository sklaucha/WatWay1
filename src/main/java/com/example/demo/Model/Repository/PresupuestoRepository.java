package com.example.demo.Model.Repository;

import com.example.demo.Model.Entities.PresupuestoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PresupuestoRepository extends JpaRepository<PresupuestoEntity, Long> {

    Optional<PresupuestoEntity> findByUsuario_Id(Long usuarioId);
}
