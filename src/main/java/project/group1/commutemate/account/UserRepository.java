package project.group1.commutemate.account;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import project.group1.commutemate.account.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    @Query("select lower(u.email) from User u "
            + "where u.avatarPresent = true and lower(u.email) in :emails")
    List<String> findAvatarPresentEmails(@Param("emails") Collection<String> normalizedEmails);
}
