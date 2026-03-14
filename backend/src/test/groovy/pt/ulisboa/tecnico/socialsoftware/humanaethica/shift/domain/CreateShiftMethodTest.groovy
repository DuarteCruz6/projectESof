package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateShiftMethodTest extends SpockTest {
    
    Activity activity = Mock()
    def shiftDto

    def setup() {
        given: "shift info"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))
        shiftDto.setParticipantsLimit(3)
        shiftDto.setLocation(SHIFT_LOCATION_1)

        _ * activity.getParticipantsNumberLimit() >> 5
        _ * activity.getShifts() >> []
    }

    def "create shift"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        
        when:
        def result = new Shift(activity, shiftDto)

        then: "checks result"
        result.startTime == IN_TWO_DAYS
        result.endTime == IN_THREE_DAYS
        result.participantsLimit == 3
        result.location == SHIFT_LOCATION_1
        result.activity == activity
        
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift dto"() {
        given: "a shift entity populated manually"
        def shift = new Shift()
        shift.setStartTime(IN_ONE_DAY)
        shift.setEndTime(IN_TWO_DAYS)
        shift.setParticipantsLimit(2)
        shift.setLocation(SHIFT_LOCATION_2)
        
        and: "a real activity to cover its internal list methods"
        def realActivity = new Activity()
        realActivity.@id = 100
        realActivity.setState(Activity.State.APPROVED)
        shift.setActivity(realActivity)

        when: "adding the shift to the real activity"
        realActivity.addShift(shift)

        then: "the activity successfully stores it (covers addShift and getShifts)"
        realActivity.getShifts().size() == 1
        realActivity.getShifts().contains(shift)

        when: "the DTO is created from the entity"
        def result = new ShiftDto(shift)

        then: "checks DTO constructor mappings"
        result.startTime == DateHandler.toISOString(IN_ONE_DAY)
        result.endTime == DateHandler.toISOString(IN_TWO_DAYS)
        result.participantsLimit == 2
        result.location == SHIFT_LOCATION_2
        result.activityId == 100
        result.getEnrollmentIds().isEmpty()
        
        when: "explicit DTO setters are used"
        result.setId(99)
        result.setActivityId(101)
        result.setEnrollmentIds(List.of(5,6,7))
        
        then: "explicit getters return the updated values"
        result.getId() == 99
        result.getActivityId() == 101
        result.getEnrollmentIds() == [5,6,7]
    }

    @Unroll
    def "create shift and violate date precedence invariants: start=#start | end=#end"() {
        given: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(start instanceof LocalDateTime ? DateHandler.toISOString(start) : start as String)
        shiftDto.setEndTime(end instanceof LocalDateTime ? DateHandler.toISOString(end) : end as String)
        shiftDto.setParticipantsLimit(2)
        shiftDto.setLocation(SHIFT_LOCATION_1)
        activity.getState() >> Activity.State.APPROVED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        start       | end           || errorMessage
        IN_TWO_DAYS | NOW           || ErrorMessage.SHIFT_START_AFTER_END
        IN_TWO_DAYS | IN_TWO_DAYS   || ErrorMessage.SHIFT_START_AFTER_END
     }

    @Unroll
    def "create shift and violate location invariant: location=#location"() {
        given:
        shiftDto.setLocation(location)
        activity.getState() >> Activity.State.APPROVED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where: "invalid data variations are"
        location               || errorMessage
        null                   || ErrorMessage.SHIFT_LOCATION_INVALID
        "   "                  || ErrorMessage.SHIFT_LOCATION_INVALID
        "Too short"            || ErrorMessage.SHIFT_LOCATION_LENGTH_INVALID
        "A" * 201              || ErrorMessage.SHIFT_LOCATION_LENGTH_INVALID
    }

    def "create shift and violate activity is required"() {
        when:
        new Shift(null, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_INVALID
    }

    def "create shift and violate start time is required"() {
        given:
        shiftDto.setStartTime(null)
        activity.getState() >> Activity.State.APPROVED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_INVALID_DATE
    }

    def "create shift and violate end time is required"() {
        given:
        shiftDto.setEndTime(null)
        activity.getState() >> Activity.State.APPROVED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_INVALID_DATE
    }

    def "create shift and violate participants limit is required"() {
        given:
        shiftDto.setParticipantsLimit(null)
        activity.getState() >> Activity.State.APPROVED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_INVALID
    }
    
    @Unroll
    def "create shift with valid dates: start=#start | end=#end"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(start instanceof LocalDateTime ? DateHandler.toISOString(start) : start as String)
        shiftDto.setEndTime(end instanceof LocalDateTime ? DateHandler.toISOString(end) : end as String)
        shiftDto.setParticipantsLimit(10)
        shiftDto.setLocation(SHIFT_LOCATION_1)
    
        when:
        new Shift(activity, shiftDto)
    
        then:
        notThrown(HEException)
    
        where:
        start       | end
        IN_ONE_DAY  | IN_THREE_DAYS
        IN_TWO_DAYS | IN_THREE_DAYS
        IN_ONE_DAY  | IN_TWO_DAYS
    }
    
    @Unroll
    def "create shift and violate activity dates boundary: start=#start | end=#end"() {
        given:
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
        activity.getState() >> Activity.State.APPROVED
        
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(start instanceof LocalDateTime ? DateHandler.toISOString(start) : start as String)
        shiftDto.setEndTime(end instanceof LocalDateTime ? DateHandler.toISOString(end) : end as String)
        shiftDto.setParticipantsLimit(10)
        shiftDto.setLocation(SHIFT_LOCATION_1)
    
        when:
        new Shift(activity, shiftDto)
    
        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
    
        where:
        start         | end          || errorMessage
        NOW           | IN_TWO_DAYS  || ErrorMessage.SHIFT_START_BEFORE_ACTIVITY_START
        IN_THREE_DAYS | IN_FOUR_DAYS || ErrorMessage.SHIFT_END_AFTER_ACTIVITY_END
    }

    @Unroll
    def "create shift and violate participants limit must be positive: limit=#limit"() {
        given:
        shiftDto.setParticipantsLimit(limit)
        activity.getState() >> Activity.State.APPROVED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_MUST_BE_POSITIVE

        where: "invalid participant limits are"
        limit || _
        0     || _
        -1    || _
        -5    || _
    }
    
    @Unroll
    def "create shift and violate activity must be approved: status=#status"() {
        given:
        activity.getState() >> status
        
        and: "a shift dto"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(DateHandler.toISOString(NOW))
        shiftDto.setEndTime(DateHandler.toISOString(IN_ONE_DAY))
        shiftDto.setParticipantsLimit(10)
        shiftDto.setLocation(SHIFT_LOCATION_1)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_NOT_APPROVED

        where:
        status || _
        Activity.State.REPORTED  || _
        Activity.State.SUSPENDED || _
    }

    def "create shift and violate activity total participants limit"() {
        given:
        def realActivity = new Activity()
        realActivity.setParticipantsNumberLimit(5)
        realActivity.setState(Activity.State.APPROVED)
        realActivity.setStartingDate(IN_ONE_DAY)
        realActivity.setEndingDate(IN_FOUR_DAYS)
        
        def existingShift = new Shift()
        existingShift.setParticipantsLimit(3)
        realActivity.addShift(existingShift)

        shiftDto.setParticipantsLimit(3)

        when:
        new Shift(realActivity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFTS_PARTICIPANTS_LIMIT_EXCEEDS_ACTIVITY_LIMIT 
    }

    def "create shift successfully when total limits exactly match activity limit"() {
        given:
        def realActivity = new Activity()
        realActivity.setParticipantsNumberLimit(2)
        realActivity.setState(Activity.State.APPROVED)
        realActivity.setStartingDate(IN_ONE_DAY)
        realActivity.setEndingDate(IN_FOUR_DAYS)
        
        def existingShift = new Shift()
        existingShift.setParticipantsLimit(1)
        realActivity.addShift(existingShift)

        shiftDto.setParticipantsLimit(1)

        when:
        def newShift = new Shift(realActivity, shiftDto)

        then:
        noExceptionThrown() 
        newShift.getParticipantsLimit() == 1
        realActivity.getShifts().size() == 2
    }
    
    def "manage shift participations"() {
        given: "a shift and a mock participation"
        def shift = new Shift()
        def participation = Mock(Participation)
        shift.setParticipantsLimit(3)

        when: "adding a participation"
        shift.addParticipation(participation)

        then: "it is present in the list (covers addParticipation and getParticipations)"
        shift.getParticipations().size() == 1
        shift.getParticipations().contains(participation)

        when: "setting a new list of participations"
        def newList = new ArrayList<Participation>()
        def anotherParticipation = Mock(Participation)
        newList.add(anotherParticipation)
        shift.setParticipations(newList)

        then: "the list is updated (covers setParticipations)"
        shift.getParticipations().size() == 1
        shift.getParticipations().get(0) == anotherParticipation

        when: "removing the participation"
        shift.removeParticipation(anotherParticipation)

        then: "the list is empty (covers removeParticipation)"
        shift.getParticipations().isEmpty()
    }
    
    def "violate participation is required"() {
        given: "a shift where we manually force the participations list to null"
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_THREE_DAYS
            
        and: "we use a custom Shift that nullifies the list before invariants check"
        def shift = new Shift()
        shift.@participations = null
        
        when: "manually invoking the private verifyInvariants method"
        shift.verifyInvariants()
    
        then: "the SHIFT_PARTICIPATION_INVALID error is thrown"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPATION_INVALID
    }
    
    def "should map participations and extract volunteer roles in constructor"() {
        given: "an activity mock"
        def mockActivity = Mock(Activity)
        mockActivity.getId() >> 100

        and: "a volunteer with a specific role"
        def mockRole = User.Role.VOLUNTEER
        def volunteer = Mock(Volunteer)
        volunteer.getRole() >> mockRole
    
        and: "a mock enrollment"
        def enrollment = Mock(pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment)
        enrollment.getId() >> 50

        and: "a shift mock"
        def shift = Mock(Shift)
        shift.getStartTime() >> IN_ONE_DAY
        shift.getEndTime() >> IN_TWO_DAYS
        shift.getActivity() >> mockActivity
        shift.getEnrollments() >> []

        and: "a participation linked to volunteer, shift, activity, and enrollment"
        def participation = Mock(Participation)
        participation.getVolunteer() >> volunteer
        participation.getShift() >> shift
        participation.getActivity() >> mockActivity
        participation.getEnrollment() >> enrollment
    
        and: "the shift now contains the participation"
        shift.getParticipations() >> [participation]
    
        when: "the ShiftDto is created"
        def shiftDto = new ShiftDto(shift)
    
        then: "the map logic correctly transformed the participation"
        shiftDto.getParticipations().size() == 1
        
        and: "the DTO contains the mapped participation data"
        shiftDto.getParticipations()[0] != null
    }
    
    def "should throw exception when shift participants limit is exceeded"() {
        given: "a real shift setup with a limit of 1"
        def shift = new Shift()
        shift.setParticipantsLimit(1)
        
        shift.setStartTime(IN_ONE_DAY)
        shift.setEndTime(IN_TWO_DAYS)

        and: "TWO mock participations to exceed the limit of 1"
        def participation1 = Mock(Participation)
        def participation2 = Mock(Participation)

        when: "we attempt to add more participations than the limit allows"
        shift.addParticipation(participation1)
        shift.addParticipation(participation2) 

        then: "the domain entity throws the expected exception"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_OVER_LIMIT
    }
    
    def "violate participants limit in private participantsNotOverLimit method"() {
        given: "a shift with a limit of 1"
        def shift = new Shift()
        shift.setParticipantsLimit(1)
    
        and: "we bypass normal setters to force 2 participations into the internal list"
        def p1 = Mock(Participation)
        def p2 = Mock(Participation)
        shift.@participations = [p1, p2]
    
        when: "the private invariant method is called"
        shift.participantsNotOverLimit()
    
        then: "the exception is thrown"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_OVER_LIMIT
    }
    
    def "violate participants limit when setting participations list directly"() {
        given: "a shift with a limit of 1"
        def shift = new Shift()
        shift.setParticipantsLimit(1)

        and: "a list containing 2 participations"
        def p1 = Mock(Participation)
        def p2 = Mock(Participation)
        def participationList = [p1, p2]

        when: "attempting to set the participations list"
        shift.setParticipations(participationList)

        then: "the exception is thrown before the list is saved"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_OVER_LIMIT
        
        and: "the internal list remains empty (or null) because it failed"
        shift.getParticipations() == null || shift.getParticipations().isEmpty()
    }
    
    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}