package project.group1.commutemate.chat;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import project.group1.commutemate.chat.RideChatReadState;

public interface RideChatReadStateRepository
        extends JpaRepository<RideChatReadState, Long> {

    Optional<RideChatReadState> findByRide_IdAndReaderEmailIgnoreCase(
            Long rideId, String readerEmail);

    List<RideChatReadState> findByRide_IdInAndReaderEmailIgnoreCase(
            Collection<Long> rideIds, String readerEmail);

    @Modifying
    @Query("update RideChatReadState s set s.readerEmail = :newEmail where lower(s.readerEmail) = lower(:oldEmail)")
    int updateReaderEmail(@Param("oldEmail") String oldEmail, @Param("newEmail") String newEmail);

    void deleteByReaderEmailIgnoreCase(String readerEmail);
}
