package net.ravik_cms.ravik_backend.calendar;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import net.ravik_cms.ravik_backend.authorization.Operation;
import net.ravik_cms.ravik_backend.authorization.RequirePermission;

@RestController
@RequestMapping("/api/v1/calender")
@RequiredArgsConstructor
public class CalenderController {
    private final CalendarService calendarService;

    @RequirePermission("CREATE_CALENDAR")
    @PostMapping("/project/{projectId}")
    public ResponseEntity<CalendarInfoDto> createCalender(@PathVariable UUID projectId,
                                                         @Valid @RequestBody CreateCalendarDto request) {
       CalendarInfoDto body =  calendarService.createCalender(projectId, request);
       return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
    // Also read for working days by the schedule and the equipment/subcontractor planning dialogs.
    @RequirePermission(value = {"READ_CALENDAR", "READ_SCHEDULE", "CREATE_EQUIPMENT", "UPDATE_EQUIPMENT",
            "CREATE_SUBCONTRACTOR", "UPDATE_SUBCONTRACTOR"}, operation = Operation.OR)
    @GetMapping("/project/{projectId}")
    public ResponseEntity<CalendarInfoDto> getCalender(@PathVariable UUID projectId){
        CalendarInfoDto body = calendarService.getCalender(projectId);
        return ResponseEntity.ok(body);
    }
    @RequirePermission("UPDATE_CALENDAR")
    @PutMapping("/{id}")
    public ResponseEntity<CalendarInfoDto> updateCalender(@PathVariable UUID id,
                                                          @Valid @RequestBody CalendarInfoDto request) {
        CalendarInfoDto body = calendarService.updateCalender(id, request);
        return ResponseEntity.ok(body);
    }
    @RequirePermission("DELETE_CALENDAR")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCalender(@PathVariable UUID id){
        calendarService.deleteCalender(id);
        return ResponseEntity.noContent().build();
    }
}
