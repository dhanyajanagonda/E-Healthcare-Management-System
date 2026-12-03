package com.ehealthcare.service;

import com.ehealthcare.entity.Slot;
import com.ehealthcare.repository.SlotRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Cuts a time range into slots, skipping any that overlap an existing slot. */
@Service
public class SlotService {

    private final SlotRepository slots;

    public SlotService(SlotRepository slots) {
        this.slots = slots;
    }

    public List<Slot> generate(Long doctorId, LocalDate date, LocalTime start, LocalTime end, int minutes) {
        List<Slot> created = new ArrayList<>();
        int from = start.toSecondOfDay() / 60;
        int to = end.toSecondOfDay() / 60;
        while (from + minutes <= to) {
            LocalTime a = LocalTime.ofSecondOfDay(from * 60L);
            LocalTime b = LocalTime.ofSecondOfDay((from + minutes) * 60L);
            if (slots.countOverlap(doctorId, date, a, b) == 0) {
                Slot s = new Slot();
                s.setDoctorId(doctorId);
                s.setSlotDate(date);
                s.setStartTime(a);
                s.setEndTime(b);
                s.setBooked(false);
                created.add(slots.save(s));
            }
            from += minutes;
        }
        return created;
    }
}
