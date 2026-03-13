package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    @OneToMany(mappedBy = "shift")
    private List<Participation> participations = new ArrayList<>();

    @ManyToMany(mappedBy = "shifts")
    private List<Enrollment> enrollments = new ArrayList<>();

    public Shift() {}

    public Shift(Activity activity, ShiftDto shiftDto) {
        setStartTime(DateHandler.toLocalDateTime(shiftDto.getStartTime()));
        setEndTime(DateHandler.toLocalDateTime(shiftDto.getEndTime()));
        setParticipantsLimit(shiftDto.getParticipantsLimit());
        setLocation(shiftDto.getLocation());
        setActivity(activity);
        if (this.activity != null) {
            this.activity.addShift(this);
        }

        verifyInvariants();
    }
    
    public void addParticipation(Participation participation) {
        if (this.participations.size() >= this.participantsLimit) {
            throw new HEException(SHIFT_PARTICIPANTS_OVER_LIMIT);
        }        
        participations.add(participation);
    }

    public List<Participation> getParticipations() {
        return participations;
    }
    
    public void setParticipations(List<Participation> participations) {
        if (participations.size() > this.participantsLimit) {
            throw new HEException(SHIFT_PARTICIPANTS_OVER_LIMIT);
        }
        this.participations = participations;
    }
    
    public void removeParticipation(Participation participation) {
        participations.remove(participation);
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

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }

    public void addEnrollment(Enrollment enrollment) {
        this.enrollments.add(enrollment);
    }

    public void removeEnrollment(Enrollment enrollment) {
        this.enrollments.remove(enrollment);
    }

    private void verifyInvariants() {
        participationIsRequired();
        activityIsRequired();
        activityIsApproved();
        startTimeIsRequired();
        endTimeIsRequired();
        participantsLimitIsRequired();
        locationIsRequired();
        locationTextValidSize();
        participantsLimitIsPositive();
        participantsNotOverLimit();
        startBeforeEnd();
        startAfterActivityStart();
        endBeforeActivityEnd();
        totalParticipantsLimitDoesNotExceedActivityLimit();
    }
    
    private void participantsNotOverLimit() {
        if (this.participations.size() > this.participantsLimit) {
            throw new HEException(SHIFT_PARTICIPANTS_OVER_LIMIT);
        }
    }
    
    private void participationIsRequired() {
        if (this.participations == null) {
            throw new HEException(SHIFT_PARTICIPATION_INVALID);
        }
    }

    private void activityIsRequired() {
        if (this.activity == null) {
            throw new HEException(SHIFT_ACTIVITY_INVALID);
        }
    }
    
    private void activityIsApproved() {
        if (this.activity.getState() != Activity.State.APPROVED) {
            throw new HEException(SHIFT_ACTIVITY_NOT_APPROVED);
        }
    }

    private void startTimeIsRequired() {
        if (this.startTime == null) {
            throw new HEException(SHIFT_INVALID_DATE, "start time");
        }
    }

    private void endTimeIsRequired() {
        if (this.endTime == null) {
            throw new HEException(SHIFT_INVALID_DATE, "end time");
        }
    }

    private void participantsLimitIsRequired() {
        if (this.participantsLimit == null) {
            throw new HEException(SHIFT_PARTICIPANTS_LIMIT_INVALID);
        }
    }

    private void locationIsRequired() {
        if (this.location == null || this.location.trim().isEmpty()) {
            throw new HEException(SHIFT_LOCATION_INVALID);
        }
    }

    private void locationTextValidSize() {
        String trimmedLocation = this.location.trim();
        if (trimmedLocation.length() < 20 || trimmedLocation.length() > 200) {
            throw new HEException(SHIFT_LOCATION_LENGTH_INVALID, this.location); 
        }
    }
    
    private void participantsLimitIsPositive() {
        if (this.participantsLimit <= 0) {
            throw new HEException(SHIFT_PARTICIPANTS_LIMIT_MUST_BE_POSITIVE);
        }
    }
    
    private void startBeforeEnd() {
        if (!this.startTime.isBefore(this.endTime)) {
            throw new HEException(SHIFT_START_AFTER_END);
        }
    }
    
    private void startAfterActivityStart() {
        if (this.startTime.isBefore(this.activity.getStartingDate())) {
            throw new HEException(SHIFT_START_BEFORE_ACTIVITY_START);
        }
    }

    private void endBeforeActivityEnd() {
        if (this.endTime.isAfter(this.activity.getEndingDate())) {
            throw new HEException(SHIFT_END_AFTER_ACTIVITY_END);
        }
    }

    private void totalParticipantsLimitDoesNotExceedActivityLimit() {
        
        int totalShiftsLimit = this.activity.getShifts().stream()
                .mapToInt(Shift::getParticipantsLimit)
                .sum();

        if (totalShiftsLimit > this.activity.getParticipantsNumberLimit()) {
            throw new HEException(SHIFTS_PARTICIPANTS_LIMIT_EXCEEDS_ACTIVITY_LIMIT);
        }
    }
}
