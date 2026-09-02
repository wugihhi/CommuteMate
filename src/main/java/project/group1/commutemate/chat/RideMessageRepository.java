package project.group1.commutemate.chat;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import project.group1.commutemate.chat.RideMessage;

public interface RideMessageRepository extends JpaRepository<RideMessage, Long> {

    List<RideMessage> findBySenderEmailIgnoreCase(String senderEmail);

    /** Initial page: newest messages first, reversed by the service for display. */
    List<RideMessage> findTop100ByRide_IdOrderByIdDesc(Long rideId);

    /** Polling cursor is ID-based, so results must also be ordered by ID. */
    List<RideMessage> findTop100ByRide_IdAndIdGreaterThanOrderByIdAsc(
            Long rideId, Long afterId);


    @Modifying
    @Query("update RideMessage m set m.senderEmail = :newEmail where lower(m.senderEmail) = lower(:oldEmail)")
    int updateSenderEmail(@Param("oldEmail") String oldEmail, @Param("newEmail") String newEmail);

    @Modifying
    @Query("update RideMessage m set m.senderName = :newName where lower(m.senderEmail) = lower(:email)")
    int updateSenderName(@Param("email") String email, @Param("newName") String newName);

    @Query("""
            select new project.group1.commutemate.chat.RideLatestMessageId(
                    message.ride.id, max(message.id))
            from RideMessage message
            where message.ride.id in :rideIds
              and lower(message.senderEmail) <> lower(:readerEmail)
            group by message.ride.id
            """)
    List<RideLatestMessageId> findLatestOtherMessageIds(
            @Param("rideIds") Collection<Long> rideIds,
            @Param("readerEmail") String readerEmail);
}
