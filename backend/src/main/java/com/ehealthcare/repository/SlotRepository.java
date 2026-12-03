package com.ehealthcare.repository;

import com.ehealthcare.entity.Slot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    List<Slot> findByDoctorIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(Long doctorId, LocalDate from);

    List<Slot> findByDoctorIdAndSlotDateOrderByStartTimeAsc(Long doctorId, LocalDate date);

    // number of existing slots of this doctor that overlap the given time range
    @Query("select count(s) from Slot s where s.doctorId = :doctorId and s.slotDate = :day "
            + "and s.startTime < :endTime and s.endTime > :startTime")
    long countOverlap(@Param("doctorId") Long doctorId, @Param("day") LocalDate day,
                      @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);

    // Atomic "book it only if still free": returns 1 if we got the slot, 0 if someone else was faster.
    @Modifying
    @Query("update Slot s set s.booked = true where s.id = :id and s.booked = false")
    int markBooked(@Param("id") Long id);

    void deleteByDoctorId(Long doctorId);
}
