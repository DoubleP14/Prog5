package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.CarDealer;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 1. feladat. A JpaRepository adja mind a negy muveletet, implementalni nem kell:
 *  1. osszes listazasa:   findAll()
 *  2. betoltes id alapjan: findById(id)
 *  3. mentes:              save(entity) - uj (id == null) es meglevo is
 *  4. torles:              delete(entity) / deleteById(id)
 */
public interface CarDealerRepository extends JpaRepository<CarDealer, Long> {
}
