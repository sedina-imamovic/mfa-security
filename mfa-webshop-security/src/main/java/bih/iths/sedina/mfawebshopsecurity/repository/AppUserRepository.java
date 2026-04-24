package bih.iths.sedina.mfawebshopsecurity.repository;

import bih.iths.sedina.mfawebshopsecurity.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
}
