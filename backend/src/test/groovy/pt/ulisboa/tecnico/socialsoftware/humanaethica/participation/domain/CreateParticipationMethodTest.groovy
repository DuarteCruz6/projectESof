package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift

import spock.lang.Unroll

import java.time.LocalDateTime


@DataJpaTest
class CreateParticipationMethodTest extends SpockTest {
    Activity activity = Mock()
    Volunteer volunteer = Mock()
    Volunteer otherVolunteer = Mock()
    Participation otherParticipation = Mock()
    Shift shift = Mock()
    
    def participationDto

    def setup() {
        given:
        participationDto = new ParticipationDto()
    }

    def "member creates a participation"() {
        given:
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        def result = new Participation(activity, volunteer, shift, participationDto)

        then: "checks results"
        result.memberRating == 5
        result.memberReview ==  MEMBER_REVIEW
        result.acceptanceDate.isBefore(LocalDateTime.now())
        result.activity == activity
        result.volunteer == volunteer
        and: "check that it is added"
        1 * activity.addParticipation(_)
        1 * volunteer.addParticipation(_)
    }

    def "create participation and violate participate once invariant"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> volunteer

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING
    }

    def "create participation and violate acceptance after deadline invariant"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberRating = null

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE
    }

    def "create participation and violate rating before end invariant"() {
        given:
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.memberRating = 5
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> ONE_DAY_AGO
        activity.getEndingDate() >> IN_TWO_DAYS
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BEFORE_END
    }

    def "create participant and violate number of participants less or equal limit invariant"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 1
        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_IS_FULL
    }

    @Unroll
    def "create participation and violate member rating in range 1..5: rating=#rating"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberRating = rating

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE

        where:
        rating << [-5,0,6,20]
    }

    @Unroll
    def "create participation and violate volunteer rating in range 1..5: rating=#rating"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.volunteerRating = rating

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE

        where:
        rating << [-5,0,6,20]
    }

    @Unroll
    def "create participation and violate volunteer review length: review=#review"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.volunteerReview = review

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }

    @Unroll
    def "create participation and violate member review length: review=#review"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberReview = review

        when:
        new Participation(activity, volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }
    
    def "create participation and violate shift not null: review=#review"() {
        given:
        activity.getParticipations() >> [otherParticipation]
        activity.getNumberOfParticipatingVolunteers() >> 2
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberReview = review

        when:
        new Participation(activity, volunteer, null, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_SHIFT_NULL

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }
    
    def "test participation dto setters and getters coverage"() {
        given:
        def dto = new ParticipationDto()

        when: "calling specific setters mentioned in coverage"
        dto.setId(999)
        dto.setActivityId(888)
        dto.setShiftId(777)
        dto.setAcceptanceDate("2026-03-12T10:00:00Z")

        then: "getters return the expected values"
        dto.getId() == 999
        dto.getActivityId() == 888
        dto.getShiftId() == 777
        dto.getAcceptanceDate() == "2026-03-12T10:00:00Z"
    }

    def "test constructor with VOLUNTEER role and review coverage"() {
        given: "a participation mock with reviews"
        Participation participation = Mock()
        participation.getId() >> 1
        participation.getShift() >> shift
        shift.getId() >> 10
        participation.getActivity() >> activity
        activity.getId() >> 20
        participation.getVolunteer() >> volunteer
        volunteer.getId() >> 30
        participation.getAcceptanceDate() >> LocalDateTime.now()
        
        and: "volunteer has submitted a review"
        participation.getVolunteerRating() >> 5
        participation.getVolunteerReview() >> "Excellent"
        participation.getMemberRating() >> 4
        participation.getMemberReview() >> "Good"

        when: "creating DTO as a VOLUNTEER"
        def dto = new ParticipationDto(participation, User.Role.VOLUNTEER)

        then: "it enters the VOLUNTEER block and the inner review block"
        dto.volunteerRating == 5
        dto.volunteerReview == "Excellent"
        dto.memberRating == 4
        dto.memberReview == "Good"
    }

    def "test constructor with VOLUNTEER role and no review coverage"() {
        given: "a participation mock without volunteer review"
        Participation participation = Mock()
        participation.getShift() >> shift
        participation.getActivity() >> activity
        participation.getVolunteer() >> volunteer
        participation.getAcceptanceDate() >> LocalDateTime.now()
        
        and: "no volunteer review exists"
        participation.getVolunteerRating() >> 5
        participation.getVolunteerReview() >> null

        when: "creating DTO as a VOLUNTEER"
        def dto = new ParticipationDto(participation, User.Role.VOLUNTEER)

        then: "it enters the VOLUNTEER block but skips the inner member info block"
        dto.volunteerRating == 5
        dto.volunteerReview == null
        dto.memberRating == null
        dto.memberReview == null
    }
    
    def "set and get participation id"() {
        given: "a participation instance"
        def participation = new Participation()
    
        when: "setting a specific id"
        participation.setId(500)
    
        then: "the id is correctly stored and retrieved"
        participation.getId() == 500
    }

    def "should map participation to DTO for volunteer role"() {
        given: "a participation with ratings and reviews from both sides"
        def participation = Mock(Participation)
        participation.getId() >> 1
        participation.getAcceptanceDate() >> NOW
        
        participation.getShift() >> Mock(Shift) { getId() >> 10 }
        participation.getActivity() >> Mock(Activity) { getId() >> 100 }
        participation.getVolunteer() >> Mock(Volunteer) { getId() >> 1000 }
        
        participation.getVolunteerRating() >> 5
        participation.getVolunteerReview() >> "Great experience!"
        participation.getMemberRating() >> 4
        participation.getMemberReview() >> "Good volunteer"
    
        when: "creating a DTO with the VOLUNTEER role"
        def dto = new ParticipationDto(participation, User.Role.VOLUNTEER)
    
        then: "basic fields are mapped"
        dto.id == 1
        dto.shiftId == 10
        dto.activityId == 100
        dto.volunteerId == 1000
    
        and: "volunteer information is always present"
        dto.volunteerRating == 5
        dto.volunteerReview == "Great experience!"
    
        and: "member information is present because volunteer has already reviewed"
        dto.memberRating == 4
        dto.memberReview == "Good volunteer"
    }
    
    def "volunteer should not see member review if volunteer review is null"() {
        given: "a participation where volunteer hasn't reviewed yet"
        def participation = Mock(Participation)
        participation.getShift() >> Mock(Shift) { getId() >> 10 }
        participation.getActivity() >> Mock(Activity) { getId() >> 100 }
        participation.getVolunteer() >> Mock(Volunteer) { getId() >> 1000 }
        
        participation.getVolunteerReview() >> null
        participation.getMemberRating() >> 5 // Member already rated
        participation.getMemberReview() >> "Excellent!"
    
        when: "creating DTO for the volunteer"
        def dto = new ParticipationDto(participation, User.Role.VOLUNTEER)
    
        then: "volunteer review is null"
        dto.volunteerReview == null
    
        and: "member rating and review are hidden (null) in the DTO"
        dto.memberRating == null
        dto.memberReview == null
    }
    
    def "should skip member and volunteer mapping when user role is NEITHER"() {
        given: "a mocked participation"
        def participation = Mock(Participation)
        participation.getId() >> 1
        participation.getAcceptanceDate() >> NOW
        participation.getShift() >> Mock(Shift) { getId() >> 10 }
        participation.getActivity() >> Mock(Activity) { getId() >> 100 }
        participation.getVolunteer() >> Mock(Volunteer) { getId() >> 1000 }
        
        and: "some reviews exist in the database"
        participation.getVolunteerRating() >> 5
        participation.getMemberRating() >> 4

        when: "creating a DTO with a role that is NOT a Member and NOT a Volunteer (e.g. null or ADMIN)"
        def dto = new ParticipationDto(participation, null) 

        then: "it evaluates the 'else if' to FALSE and skips assigning any reviews"
        dto.id == 1
        dto.volunteerRating == null
        dto.memberRating == null
        dto.volunteerReview == null
        dto.memberReview == null
    }
    
    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}