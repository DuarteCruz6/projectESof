package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;

import java.time.LocalDateTime;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Entity
@Table(name = "shift")
public class Shift {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer participantsLimit;
    private String location;

    @ManyToOne
    private Activity activity;

    public Shift() {}

    public Shift(Activity activity, ShiftDto shiftDto) {
        setStartTime(DateHandler.toLocalDateTime(shiftDto.getStartTime()));
        setEndTime(DateHandler.toLocalDateTime(shiftDto.getEndTime()));
        setParticipantsLimit(shiftDto.getParticipantsLimit());
        setLocation(shiftDto.getLocation());
        setActivity(activity);
        this.activity.addShift(this);
        
        verifyInvariants();
    }

    public Integer getId() {
        return id;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Integer getParticipantsLimit() {
        return participantsLimit;
    }

    public void setParticipantsLimit(Integer participantsLimit) {
        this.participantsLimit = participantsLimit;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    private void verifyInvariants() {
        startBeforeEnd();
    }

    private void startBeforeEnd() {
        if (!this.startTime.isBefore(this.endTime)) {
            throw new HEException(SHIFT_START_AFTER_END);
        }
    }
}
