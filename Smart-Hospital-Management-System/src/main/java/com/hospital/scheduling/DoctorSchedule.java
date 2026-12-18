package com.hospital.scheduling;
import java.time.*;
import java.util.*;

public class DoctorSchedule {
    private final Map<DayOfWeek, TimeRange> weeklyHours=new EnumMap<>(DayOfWeek.class);
    public DoctorSchedule(Map<DayOfWeek, TimeRange> hours) { weeklyHours.putAll(hours); }
    public Optional<TimeRange> hoursOn(DayOfWeek day) { return Optional.ofNullable(weeklyHours.get(day)); }
    public boolean isEmpty() { return weeklyHours.isEmpty(); }
    
    public boolean isWithinWorkingHours(LocalDateTime start, int minutes) {
        localDateTime end = start.plusMinutes(minutes);
        DayOfWeek day = start.getDayOfWeek();
        TimeRange hours = weeklyHours.get(day);
       return hours != null && end.toLocalDate().equals(start.toLocalDate())
                && !start.toLocalTime().isBefore(hours.start()) && !end.toLocalTime().isAfter(hours.end());
    }

    public String toSpec() {
        StringJoiner out = new StringJoiner(";");
        weeklyHours.forEach((d, r) -> out.add(d + "=" + r.start() + "-" + r.end()));
        return out.toString();
    }

    public static DoctorSchedule fromSpec(String spec) {
        Map<DayOfWeek, TimeRange> map = new EnumMap<>(DayOfWeek.class);
        for (String part : spec.split(";")) {
            if (part.isBlank()) continue;
            String[] dayAndRange = part.split("=");
            String[] times = dayAndRange[1].split("-");
            map.put(DayOfWeek.valueOf(dayAndRange[0]),
                    new TimeRange(LocalTime.parse(times[0]), LocalTime.parse(times[1])));
        }
        return new DoctorSchedule(map);
    }
}
