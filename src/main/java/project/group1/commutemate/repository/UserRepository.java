package project.group1.commutemate.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import project.group1.commutemate.model.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);
}