package project.group1.commutemate.riderequest;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import project.group1.commutemate.riderequest.RequestStatus;
import project.group1.commutemate.riderequest.RideRequest;

public interface RideRequestRepository extends JpaRepository<RideRequest, Long> {

    // Finds a ride request by the ride id and rider email, ignoring case
    Optional<RideRequest> findByRideIdAndRiderEmailIgnoreCase(Long rideId, String riderEmail);

    // Checks whether a rider has a request in one of the allowed statuses for this ride.
    boolean existsByRide_IdAndRiderEmailIgnoreCaseAndStatusIn(
            Long rideId, String riderEmail, Collection<RequestStatus> statuses);

    // Finds all ride requests for a specific rider ordered by the last updated time 
    @EntityGraph(attributePaths = "ride")
    List<RideRequest> findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(String riderEmail);

    // Finds all ride requests for rides driven by a specific driver ordered by the last updated time 
    @EntityGraph(attributePaths = "ride")
    List<RideRequest> findByRide_DriverEmailIgnoreCaseOrderByUpdatedAtDesc(String driverEmail);

    // Epic 4: finds a driver's requests waiting on an arrival confirmation.
    // Needed because the ride may have already departed by the time the
    // driver clicks "Arrived", so it can no longer be found via an
    // upcoming-only ride lookup.
    @EntityGraph(attributePaths = "ride")
    List<RideRequest> findByRide_DriverEmailIgnoreCaseAndStatus(String driverEmail, RequestStatus status);


    @Modifying
    @Query("update RideRequest r set r.riderEmail = :newEmail where lower(r.riderEmail) = lower(:oldEmail)")
    int updateRiderEmail(@Param("oldEmail") String oldEmail, @Param("newEmail") String newEmail);

    // Read-only lookup used when rendering a rider identity to the ride owner.
    // Fetch the ride in the same query so avatar authorization never relies on OSIV/lazy loading.
    @EntityGraph(attributePaths = "ride")
    @Query("select request from RideRequest request where request.id = :id")
    Optional<RideRequest> findByIdWithRide(@Param("id") Long id);

    // Reads only the immutable parent id so service methods can always lock
    // ride -> request in the same order and avoid cyclic DB waits.
    @Query("select request.ride.id from RideRequest request where request.id = :id")
    Optional<Long> findRideIdById(@Param("id") Long id);

    // Finds a ride request by its id and locks it
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from RideRequest request join fetch request.ride where request.id = :id")
    Optional<RideRequest> findByIdForUpdate(@Param("id") Long id);

    // Epic 4: finds all requests for a ride in a given status, e.g. everyone
    // who confirmed boarding, so the driver's arrival can complete them all.
    List<RideRequest> findByRide_IdAndStatus(Long rideId, RequestStatus status);
}
