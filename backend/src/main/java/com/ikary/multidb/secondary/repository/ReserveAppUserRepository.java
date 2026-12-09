package com.ikary.multidb.secondary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ikary.multidb.entity.AppUser;

/** Copia degli account nella riserva (altro_db): serve al login quando il primario non risponde. */
public interface ReserveAppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    List<AppUser> findAllByOrderByUsernameAsc();
}
