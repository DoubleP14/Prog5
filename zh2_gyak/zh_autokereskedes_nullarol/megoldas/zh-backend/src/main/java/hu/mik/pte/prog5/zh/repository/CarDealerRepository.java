package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.CarDealer;
import org.springframework.data.jpa.repository.JpaRepository;

// findAll, findById, save, delete: mind a JpaRepository-bol jon
public interface CarDealerRepository extends JpaRepository<CarDealer, Long> {
}
