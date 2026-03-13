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
        shift.getActivity() >> activity
        shift.getParticipations() >> []
        activity.getShifts() >> []
    }

    def "member creates a participation"() {
        given:
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3

        when:
        def result = new Participation(volunteer, shift, participationDto)

        then: "checks results"
        result.memberRating == 5
        result.memberReview ==  MEMBER_REVIEW
        result.acceptanceDate.isBefore(LocalDateTime.now())
        result.activity == activity
        result.volunteer == volunteer
        and: "check that it is added"
        1 * shift.addParticipation(_)
        1 * volunteer.addParticipation(_)
    }

    def "create participation and violate participate once invariant"() {
        given: "Create isolated mocks to avoid setup() contamination"
        Shift testShift = Mock(Shift)
        Activity testActivity = Mock(Activity)
        
        and: "Wire them up"
        testShift.getActivity() >> testActivity
        testShift.getParticipations() >> [otherParticipation]
        
        testActivity.getParticipantsNumberLimit() >> 3
        testActivity.getApplicationDeadline() >> TWO_DAYS_AGO
        testActivity.getEndingDate() >> ONE_DAY_AGO
        
        otherParticipation.getVolunteer() >> volunteer

        when: "Pass the fresh testShift instead of the class-level shift"
        new Participation(volunteer, testShift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING
    }

    def "create participation and violate acceptance after deadline invariant"() {
        given:
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberRating = null

        when:
        new Participation(volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE
    }

    def "create participation and violate rating before end invariant"() {
        given:
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.memberRating = 5
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> ONE_DAY_AGO
        activity.getEndingDate() >> IN_TWO_DAYS
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        new Participation(volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BEFORE_END
    }

    def "create participant and violate number of participants less or equal limit invariant"() {
        given: "Create isolated mocks to avoid setup() contamination"
        Shift testShift = Mock(Shift)
        Activity testActivity = Mock(Activity)
        Participation anotherParticipation = Mock(Participation)

        and: "Wire them up"
        testShift.getActivity() >> testActivity
        testShift.getParticipations() >> [otherParticipation, anotherParticipation]
        
        testActivity.getParticipantsNumberLimit() >> 1
        testActivity.getApplicationDeadline() >> TWO_DAYS_AGO
        testActivity.getEndingDate() >> ONE_DAY_AGO
        
        otherParticipation.getVolunteer() >> otherVolunteer
        volunteer.getParticipations() >> [otherParticipation]

        when: "Pass the fresh testShift instead of the class-level shift"
        new Participation(volunteer, testShift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_IS_FULL
    }

    @Unroll
    def "create participation and violate member rating in range 1..5: rating=#rating"() {
        given:
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberRating = rating

        when:
        new Participation(volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE

        where:
        rating << [-5,0,6,20]
    }

    @Unroll
    def "create participation and violate volunteer rating in range 1..5: rating=#rating"() {
        given:
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.volunteerRating = rating

        when:
        new Participation(volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE

        where:
        rating << [-5,0,6,20]
    }

    @Unroll
    def "create participation and violate volunteer review length: review=#review"() {
        given:
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.volunteerReview = review

        when:
        new Participation(volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }

    @Unroll
    def "create participation and violate member review length: review=#review"() {
        given:
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberReview = review

        when:
        new Participation(volunteer, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }
    
    def "create participation and violate shift not null: review=#review"() {
        given:
        activity.getShifts() >> [shift]
        shift.getParticipations() >> [otherParticipation]
        activity.getApplicationDeadline() >> TWO_DAYS_AGO
        activity.getEndingDate() >> ONE_DAY_AGO
        activity.getParticipantsNumberLimit() >> 3
        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberReview = review

        when:
        new Participation(volunteer, null, participationDto)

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
    
    def "get participations and count when activity has no shifts"() {
        given: "an activity with the default empty shift list"
        def activity = new Activity()

        when: "fetching participations"
        def participations = activity.getParticipations()
        def count = activity.getNumberOfParticipatingVolunteers()

        then: "results are empty and zero"
        participations.isEmpty()
        count == 0
    }

    def "get participations and count when activity has shifts but no participations"() {
        given: "an activity"
        def activity = new Activity()
        
        and: "a mocked shift that returns an empty list of participations"
        def shift = Mock(Shift)
        _ * shift.getParticipations() >> []
        
        activity.addShift(shift)

        when: "fetching participations"
        def participations = activity.getParticipations()
        def count = activity.getNumberOfParticipatingVolunteers()

        then: "results are empty and zero"
        participations.isEmpty()
        count == 0
    }

    def "get participations and count when activity has multiple shifts with participations"() {
        given: "an activity"
        def activity = new Activity()

        and: "mocked participations"
        def p1 = Mock(Participation)
        def p2 = Mock(Participation)
        def p3 = Mock(Participation)

        and: "mocked shifts with varying amounts of participations"
        def shift1 = Mock(Shift)
        _ * shift1.getParticipations() >> [p1, p2]

        def shift2 = Mock(Shift)
        _ * shift2.getParticipations() >> [p3]

        def shift3 = Mock(Shift)
        _ * shift3.getParticipations() >> []

        and: "add shifts to the activity"
        activity.addShift(shift1)
        activity.addShift(shift2)
        activity.addShift(shift3)

        when: "fetching participations"
        def participations = activity.getParticipations()
        def count = activity.getNumberOfParticipatingVolunteers()

        then: "it successfully aggregates all participations across all shifts"
        participations.size() == 3
        participations.containsAll([p1, p2, p3])
        count == 3
    }
    
    def "delete removes participation from both shift and volunteer"() {
        given: "a participation with a mock shift and volunteer"
        def participation = new Participation()
        def shift = Mock(Shift)
        def volunteer = Mock(Volunteer)
        
        participation.setShift(shift)
        participation.setVolunteer(volunteer)

        when: "delete is called"
        participation.delete()

        then: "it triggers removal methods on both dependencies"
        1 * shift.removeParticipation(participation)
        1 * volunteer.deleteParticipation(participation)
    }

    def "delete does not crash when shift and volunteer are null"() {
        given: "an empty participation"
        def participation = new Participation()

        when: "delete is called"
        participation.delete()

        then: "it safely evaluates the null checks and no exception is thrown"
        noExceptionThrown()
    }

    def "getActivity returns null if shift is null"() {
        given: "an empty participation"
        def participation = new Participation()

        expect:
        participation.getActivity() == null
    }

    def "getActivity returns activity if shift is not null"() {
        given: "a participation linked to a mocked shift"
        def participation = new Participation()
        def shift = Mock(Shift)
        def expectedActivity = Mock(Activity)
        
        shift.getActivity() >> expectedActivity
        participation.setShift(shift)

        expect:
        participation.getActivity() == expectedActivity
    }
    
    def "participateOnce throws exception when activity is null"() {
        given: "a participation and a shift with NO activity"
        def participation = new Participation()
        def shift = Mock(Shift)
        shift.getActivity() >> null
        participation.setShift(shift)
        
        when: "triggering invariants"
        participation.memberRating(new ParticipationDto())

        then: "it fails on the very first check"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACTIVITY_NOT_FOUND
    }

    def "numberOfParticipantsLessOrEqualLimit throws exception when activity is null"() {
        given: "a spied participation to intercept internal method calls"
        def participation = Spy(new Participation())
        def shift = Mock(Shift)
        def mockActivity = Mock(Activity)
        
        participation.setShift(shift)
        shift.getParticipations() >> []
        
        and: "getActivity() returns an Activity for the 1st check, but null for the 2nd"
        participation.getActivity() >>> [mockActivity, null]
        
        when: "triggering invariants"
        participation.memberRating(new ParticipationDto())

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACTIVITY_NOT_FOUND
    }

    def "acceptanceAfterDeadline throws exception when activity is null"() {
        given: "a spied participation"
        def participation = Spy(new Participation())
        def shift = Mock(Shift)
        def mockActivity = Mock(Activity)
        
        participation.setShift(shift)
        shift.getParticipations() >> []
        _ * mockActivity.getParticipantsNumberLimit() >> 5
        
        and: "getActivity() returns an Activity for 1st & 2nd checks, but null for the 3rd"
        participation.getActivity() >>> [mockActivity, mockActivity, null]
        
        when: "triggering invariants"
        participation.memberRating(new ParticipationDto())

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACTIVITY_NOT_FOUND
    }

    def "ratingAfterEnd throws exception when activity is null"() {
        given: "a spied participation"
        def participation = Spy(new Participation())
        def shift = Mock(Shift)
        def mockActivity = Mock(Activity)
        
        participation.setShift(shift)
        participation.setAcceptanceDate(LocalDateTime.now())
        shift.getParticipations() >> []
        
        _ * mockActivity.getParticipantsNumberLimit() >> 5
        _ * mockActivity.getApplicationDeadline() >> LocalDateTime.now().minusDays(1)
        
        and: "getActivity() returns Activity for 1st, 2nd, 3rd checks, but null for the 4th"
        participation.getActivity() >>> [mockActivity, mockActivity, mockActivity, null]
        
        when: "triggering invariants"
        participation.memberRating(new ParticipationDto())

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACTIVITY_NOT_FOUND
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}