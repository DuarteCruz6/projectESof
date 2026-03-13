package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser;

import java.security.Principal;
import java.util.List;

@RestController
public class ShiftController {
    @Autowired
    private ShiftService shiftService;

    private static final Logger logger = LoggerFactory.getLogger(ShiftController.class);

    @PostMapping("/activities/{activityId}/shifts")
    @PreAuthorize("(hasRole('ROLE_MEMBER'))")
    public ShiftDto createShift(Principal principal, @PathVariable Integer activityId, @Valid @RequestBody ShiftDto shiftDto) {
        return shiftService.createShift(activityId, shiftDto);
    }
    
    @GetMapping("/activities/{activityId}/shifts")
    public List<ShiftDto> getShiftsByActivity(@PathVariable Integer activityId) {
        return shiftService.getShiftsByActivity(activityId);
    }
    
    @GetMapping("/shifts/{shiftId}/participations")
    public List<ParticipationDto> getParticipations(@PathVariable Integer shiftId) {
        return shiftService.getParticipations(shiftId);
    }
}