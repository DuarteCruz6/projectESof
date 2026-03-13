package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.repository.ShiftRepository;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.repository.ActivityRepository;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.ParticipationRepository;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;

import java.util.Comparator;
import java.util.List;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Service
public class ShiftService {

    @Autowired
    private ShiftRepository shiftRepository;
    @Autowired
    private ActivityRepository activityRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ShiftDto createShift(Integer activityId, ShiftDto shiftDto) {
        if (shiftDto == null) throw new HEException(SHIFT_REQUIRES_INFORMATION);

        if (activityId == null) throw new HEException(ACTIVITY_NOT_FOUND);
        Activity activity = activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));

        Shift shift = new Shift(activity, shiftDto);

        shiftRepository.save(shift);

        return new ShiftDto(shift);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ShiftDto> getShiftsByActivity(Integer activityId) {
        if (activityId == null) throw new HEException(ACTIVITY_NOT_FOUND);
        activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));

        return shiftRepository.getShiftsByActivityId(activityId).stream()
                .sorted(Comparator.comparing(Shift::getStartTime))
                .map(shift -> new ShiftDto(shift))
                .toList();
    }
    
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ParticipationDto> getParticipations(Integer shiftId) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new HEException(SHIFT_NOT_FOUND, shiftId));
                
        return shift.getParticipations().stream()
                .map(participation -> {
                    User.Role role = (participation.getVolunteer() != null) ? 
                                     participation.getVolunteer().getRole() : 
                                     User.Role.VOLUNTEER;
                    return new ParticipationDto(participation, role);
                })
                .toList();
    }   
}