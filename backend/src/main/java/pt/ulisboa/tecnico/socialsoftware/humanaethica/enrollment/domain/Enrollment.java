package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Entity
public class Enrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private String motivation;
    private LocalDateTime enrollmentDateTime;
    @ManyToOne
    private Volunteer volunteer;

    @ManyToMany
    private List<Shift> shifts = new ArrayList<>();
    
    @OneToOne(mappedBy = "enrollment")
    private Participation participation;

    public Enrollment() {}

    public Enrollment(Volunteer volunteer, List<Shift> shifts, EnrollmentDto enrollmentDto) {
        setVolunteer(volunteer);
        setMotivation(enrollmentDto.getMotivation());
        setEnrollmentDateTime(LocalDateTime.now());

        if (shifts != null) {
            for (Shift shift : shifts) {
                this.addShift(shift);
            }
        }

        verifyInvariants();
    }

    public void update(List<Shift> newShifts, EnrollmentDto enrollmentDto) {  
        setMotivation(enrollmentDto.getMotivation());
        
        for (Shift shift : new ArrayList<>(this.shifts)) {
            removeShift(shift); 
        }
        
        if (newShifts != null) {
            for (Shift shift : newShifts) {
                addShift(shift); 
            }
        }

        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();
    }

    public void delete(){
        volunteer.removeEnrollment(this);

        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();

        for (Shift shift : new ArrayList<>(shifts)) {
            removeShift(shift);
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMotivation() {
        return motivation;
    }

    public void setMotivation(String motivation) {
        this.motivation = motivation;
    }

    public LocalDateTime getEnrollmentDateTime() {
        return enrollmentDateTime;
    }

    public void setEnrollmentDateTime(LocalDateTime enrollmentDateTime) {
        this.enrollmentDateTime = enrollmentDateTime;
    }

    public Activity getActivity() {
        return this.shifts.get(0).getActivity();
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }

    public void setVolunteer(Volunteer volunteer) {
        this.volunteer = volunteer;
        this.volunteer.addEnrollment(this);
    }

    public List<Shift> getShifts() {
        return shifts;
    }

    public void addShift(Shift shift) {
        this.shifts.add(shift);
        shift.addEnrollment(this);
    }

    public void removeShift(Shift shift) {
        this.shifts.remove(shift);
        shift.removeEnrollment(this);
    }
    
    public Participation getParticipation() {
        return participation;
    }

    public void setParticipation(Participation participation) {
        this.participation = participation;
    }

    private void verifyInvariants() {
        shiftsAreRequired();
        motivationIsRequired();
        enrollOnce();
        enrollBeforeDeadline();
        shiftsBelongToSameActivity();
        shiftsDoNotOverlap();
    }

    private void motivationIsRequired() {
        if (this.motivation == null || this.motivation.trim().length() < 10) {
            throw new HEException(ENROLLMENT_REQUIRES_MOTIVATION);
        }
    }

    private void enrollOnce() {
        if (this.shifts.stream().anyMatch(shift -> shift.getEnrollments().stream()
                .anyMatch(enrollment -> enrollment != this && enrollment.getVolunteer() == this.volunteer))) {
            throw new HEException(ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED);
        }
    }

    private void enrollBeforeDeadline() {
        Activity targetActivity = this.shifts.get(0).getActivity();
        if (this.enrollmentDateTime.isAfter(targetActivity.getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void editOrDeleteEnrollmentBeforeDeadline() {
        if (this.shifts.isEmpty()) return;
        Activity targetActivity = this.shifts.get(0).getActivity();
        if (LocalDateTime.now().isAfter(targetActivity.getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void shiftsAreRequired() {
        if (this.shifts.isEmpty()) {
            throw new HEException(ENROLLMENT_REQUIRES_SHIFTS);
        }
    }

    private void shiftsBelongToSameActivity() {
        if (this.shifts.size() > 1) {
            Activity firstShiftActivity = this.shifts.get(0).getActivity();
            
            for (int i = 1; i < this.shifts.size(); i++) {
                if (!this.shifts.get(i).getActivity().equals(firstShiftActivity)) {
                    throw new HEException(ENROLLMENT_SHIFTS_HAVE_DIFFERENT_ACTIVITIES);
                }
            }
        }
    }

    private void shiftsDoNotOverlap() {
        if (this.shifts.size() > 1) {
            for (int i = 0; i < this.shifts.size(); i++) {
                Shift shift1 = this.shifts.get(i);
                for (int j = i + 1; j < this.shifts.size(); j++) {
                    Shift shift2 = this.shifts.get(j);
                    
                    if (shift1.getStartTime().isBefore(shift2.getEndTime()) && 
                        shift2.getStartTime().isBefore(shift1.getEndTime())) {
                        throw new HEException(ENROLLMENT_SHIFTS_OVERLAP);
                    }
                }
            }
        }
    }
}
