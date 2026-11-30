package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByFuenteAndActivoTrueOrderByCategoriaAscServicioAscPrecioAsc(String fuente);
    Optional<Producto> findFirstByIdProductoAndIdServicioAndFuenteAndActivoTrue(Integer idProducto, Integer idServicio, String fuente);
    long countByFuente(String fuente);

    @Modifying
    @Query("delete from Producto p where p.fuente = :fuente")
    void eliminarPorFuente(String fuente);
}
