package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/shifts")
public class ShiftController {
    @Autowired
    private ShiftService shiftService;

    private static final Logger logger = LoggerFactory.getLogger(ShiftController.class);

    @PostMapping()
    @PreAuthorize("(hasRole('ROLE_MEMBER'))")
    public ShiftDto createShift(@Valid @RequestBody ShiftDto shiftDto){
        return shiftService.createShift(shiftDto.getActivityId(), shiftDto);
    }
}
