package project.group1.commutemate.account;

import org.springframework.data.jpa.repository.JpaRepository;

import project.group1.commutemate.account.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);
}