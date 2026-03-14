package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_ACTIVITY_NOT_FOUND;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_IS_FULL;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_RATING_BEFORE_END;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_SHIFT_NULL;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_ENROLLMENT_NULL;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_SHIFT_NOT_IN_ENROLLMENT;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;

@Entity
public class Participation {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private LocalDateTime acceptanceDate;
    private Integer volunteerRating;
    private Integer memberRating;
    private String volunteerReview;
    private String memberReview;

    @ManyToOne
    private Volunteer volunteer;
    @ManyToOne
    private Shift shift;
    @OneToOne(optional = false)
    private Enrollment enrollment;

    public Participation() {}

    public Participation(Volunteer volunteer, Enrollment enrollment, Shift shift, ParticipationDto participationDto){
        setShift(shift);
        setEnrollment(enrollment);
        setVolunteer(volunteer);
        setAcceptanceDate(LocalDateTime.now());
        setMemberRating(participationDto.getMemberRating());
        setMemberReview(participationDto.getMemberReview());
        setVolunteerRating(participationDto.getVolunteerRating());
        setVolunteerReview(participationDto.getVolunteerReview());
        verifyInvariants();
    }
    
    public void setShift(Shift shift) {
        this.shift = shift;
        if (this.shift != null) {
            this.shift.addParticipation(this);
        }
    }
    
    public Shift getShift() {
        return shift;
    }
    
    public void shiftNotNull() {
        if (shift == null) {
            throw new HEException(PARTICIPATION_SHIFT_NULL);
        }
    }
    
    public void setEnrollment(Enrollment enrollment) {
        this.enrollment = enrollment;
    }
    
    public Enrollment getEnrollment() {
        return enrollment;
    }
    
    public void enrollmentNotNull() {
        if (enrollment == null) {
            throw new HEException(PARTICIPATION_ENROLLMENT_NULL);
        }
    }

    public void memberRating(ParticipationDto participationDto){
        setMemberRating(participationDto.getMemberRating());
        setMemberReview(participationDto.getMemberReview());
        verifyInvariants();
    }

    public void volunteerRating(ParticipationDto participationDto){
        setVolunteerRating(participationDto.getVolunteerRating());
        setVolunteerReview(participationDto.getVolunteerReview());
        verifyInvariants();
    }

    public void delete(){
        if (volunteer != null) {
            volunteer.deleteParticipation(this);
        }
        if (shift != null) {
            shift.removeParticipation(this);
        }
        if (enrollment != null) {
            enrollment.setParticipation(null);
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }


    public LocalDateTime getAcceptanceDate() {
        return acceptanceDate;
    }
    
    public Activity getActivity() {
        return this.shift != null ? this.shift.getActivity() : null;
    }

    public void setAcceptanceDate(LocalDateTime acceptanceDate) {
        this.acceptanceDate = acceptanceDate;
    }

    public Integer getVolunteerRating() {
        return volunteerRating;
    }

    public void setVolunteerRating(Integer rating) {
        this.volunteerRating = rating;
    }

    public Integer getMemberRating() {
        return memberRating;
    }

    public void setMemberRating(Integer rating) {
        this.memberRating = rating;
    }

    public String getVolunteerReview() {
        return volunteerReview;
    }

    public void setVolunteerReview(String volunteerReview) {
        this.volunteerReview = volunteerReview;
    }

    public String getMemberReview() {
        return memberReview;
    }

    public void setMemberReview(String memberReview) {
        this.memberReview = memberReview;
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }

    public void setVolunteer(Volunteer volunteer) {
        this.volunteer = volunteer;
        this.volunteer.addParticipation(this);
    }

    private void verifyInvariants() {
        shiftNotNull();
        participateOnce();
        numberOfParticipantsLessOrEqualLimit();
        acceptanceAfterDeadline();
        ratingAfterEnd();
        ratingBetweenOneAndFive();
        reviewSizeIsCorrect();
        enrollmentContainsShiftOfParticipation();
    }
    
    private void enrollmentContainsShiftOfParticipation() {
        if (this.enrollment != null && !this.enrollment.getShifts().contains(this.shift)) {
            throw new HEException(PARTICIPATION_SHIFT_NOT_IN_ENROLLMENT);
        }
    }

    private void participateOnce() {
        Activity activity = getActivity();
        if (activity == null) {
            throw new HEException(PARTICIPATION_ACTIVITY_NOT_FOUND);
        }
    
        boolean alreadyParticipating = this.shift.getParticipations().stream()
                .anyMatch(p -> p != this && p.getVolunteer() == this.volunteer);
    
        if (alreadyParticipating) {
            throw new HEException(PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING);
        }
    }

    private void numberOfParticipantsLessOrEqualLimit() {
        Activity activity = getActivity();
        if (activity == null) {
            throw new HEException(PARTICIPATION_ACTIVITY_NOT_FOUND);
        }
    
        long totalParticipations = this.shift.getParticipations().size();
    
        if (totalParticipations > activity.getParticipantsNumberLimit()) {
            throw new HEException(PARTICIPATION_IS_FULL);
        }
    }

    private void acceptanceAfterDeadline() {
        Activity activity = getActivity();
        if (activity == null) {
            throw new HEException(PARTICIPATION_ACTIVITY_NOT_FOUND);
        }
    
        if (this.acceptanceDate.isBefore(activity.getApplicationDeadline())) {
            throw new HEException(PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE);
        }
    }

    private void ratingAfterEnd() {
        Activity activity = getActivity();
        if (activity == null) {
            throw new HEException(PARTICIPATION_ACTIVITY_NOT_FOUND);
        }
    
        if ((volunteerRating != null || memberRating != null) &&
                LocalDateTime.now().isBefore(activity.getEndingDate())) {
            throw new HEException(PARTICIPATION_RATING_BEFORE_END);
        }
    }


    private void ratingBetweenOneAndFive() {
        if (volunteerRating != null && (volunteerRating < 1 || volunteerRating > 5)) {
            throw new HEException(PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE, volunteerRating);
        }

        if (memberRating != null && (memberRating < 1 || memberRating > 5)) {
            throw new HEException(PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE, memberRating);
        }
    }

    private void reviewSizeIsCorrect() {
        if (volunteerReview != null && (volunteerReview.length() < 10 || volunteerReview.length() > 100)) {
            throw new HEException(PARTICIPATION_REVIEW_LENGTH_INVALID, volunteerReview.length());
        }

        if (memberReview != null && (memberReview.length() < 10 || memberReview.length() > 100)) {
            throw new HEException(PARTICIPATION_REVIEW_LENGTH_INVALID, memberReview.length());
        }
    }
}


