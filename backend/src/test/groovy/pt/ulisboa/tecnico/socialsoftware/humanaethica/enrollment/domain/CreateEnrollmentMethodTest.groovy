package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User

import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateEnrollmentMethodTest extends SpockTest {
    Activity activity = Mock()
    Volunteer volunteer = Mock()
    Volunteer otherVolunteer = Mock()
    Enrollment otherEnrollment = Mock()
    def enrolmentDto

    def setup() {
        given: "enrolment info"
        enrolmentDto = new EnrollmentDto()
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1
    }

    def "create enrollment"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        def shift = mockShift(activity)

        when:
        def result = new Enrollment(volunteer, [shift], enrolmentDto)

        then: "checks results"
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.enrollmentDateTime.isBefore(LocalDateTime.now())
        result.getActivity() == activity
        result.volunteer == volunteer
        and: "check that it is added"
        1 * volunteer.addEnrollment(_)
    }

    @Unroll
    def "create enrollment and violate motivation is required invariant: motivation=#motivation"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        otherEnrollment.getVolunteer() >> otherVolunteer
        and:
        enrolmentDto.motivation = motivation
        def shift = mockShift(activity)

        when:
        new Enrollment(volunteer, [shift], enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        motivation || errorMessage
        null       || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "   "      || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "< 10"     || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
    }

    def "create enrollment and violate enrollment before deadline invariant"() {
        given:
        activity.getApplicationDeadline() >> ONE_DAY_AGO
        otherEnrollment.getVolunteer() >> otherVolunteer
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1
        def shift = mockShift(activity)

        when:
        new Enrollment(volunteer, [shift], enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_AFTER_DEADLINE
    }

    def "create enrollment and violate enroll once invariant"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        and: "mock a shift where the volunteer is already enrolled"
        def existingEnrollment = Mock(Enrollment)
        existingEnrollment.getVolunteer() >> volunteer
        def shift = mockShiftWithEnrollments(activity, [existingEnrollment])

        when:
        new Enrollment(volunteer, [shift], enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED
    }

    @Unroll
    def "create enrollment and violate shifts-required invariant: shifts=#shifts"() {
        given:
        activity.getEnrollments() >> []
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(volunteer, shifts, enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_REQUIRES_SHIFTS

        where:
        shifts || _
        null   || _
        []     || _
    }

    def "enrollment dto includes shift data"() {
        given:
        activity.getEnrollments() >> []
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getId() >> 77
        activity.getParticipations() >> []
        def shift = mockShift(activity)
        shift.getId() >> 99
        shift.getStartTime() >> IN_TWO_DAYS
        shift.getEndTime() >> IN_THREE_DAYS
        shift.getParticipantsLimit() >> 5
        shift.getLocation() >> "location with enough length"
        shift.getActivity() >> activity
        shift.getEnrollments() >> []
        shift.getParticipations() >> []
        and:
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        def enrollment = new Enrollment(volunteer, [shift], enrolmentDto)
        def dto = new EnrollmentDto(enrollment)

        then:
        dto.getShifts().size() == 1
        dto.getShifts().get(0).getId() == 99
        dto.getShifts().get(0).getParticipantsLimit() == 5
        dto.getShifts().get(0).getLocation() == "location with enough length"
        dto.getShifts().get(0).getActivityId() == 77
    }

    def "create enrollment with multiple shifts belonging to the same activity"() {
        given:
        activity.getEnrollments() >> []
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1
        def shift1 = mockShift(activity)
        def shift2 = mockShift(activity)

        when:
        shift1.getStartTime() >> LocalDateTime.now().plusDays(1)
        shift1.getEndTime() >> LocalDateTime.now().plusDays(2)

        shift2.getStartTime() >> LocalDateTime.now().plusDays(3)
        shift2.getEndTime() >> LocalDateTime.now().plusDays(4)
        
        def result = new Enrollment(volunteer, [shift1, shift2], enrolmentDto)

        then:
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.getActivity() == activity
        result.shifts.size() == 2
        result.shifts.contains(shift1)
        result.shifts.contains(shift2)
        and:
        1 * volunteer.addEnrollment(_)
    }

    def "create enrollment and violate shifts belong to same activity invariant"() {
        given:
        activity.getEnrollments() >> []
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1
        def shift1 = mockShift(activity)

        and:
        Activity activity2 = Mock()
        def shift2 = mockShift(activity2)

        when:
        new Enrollment(volunteer, [shift1, shift2], enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_HAVE_DIFFERENT_ACTIVITIES
    }

    @Unroll
    def "create enrollment with multiple non-overlapping shifts: #scenario"() {
        given:
        activity.getEnrollments() >> []
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        and:
        def shift1 = mockShift(activity)
        shift1.getStartTime() >> s1Start
        shift1.getEndTime() >> s1End

        def shift2 = mockShift(activity)
        shift2.getStartTime() >> s2Start
        shift2.getEndTime() >> s2End

        when:
        def result = new Enrollment(volunteer, [shift1, shift2], enrolmentDto)

        then:
        result.shifts.size() == 2
        result.shifts.contains(shift1)
        result.shifts.contains(shift2)

        where:
        scenario         | s1Start                         | s1End                           | s2Start                         | s2End
        "shift 1 first"  | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(2) | LocalDateTime.now().plusDays(3) | LocalDateTime.now().plusDays(4)
        "shift 2 first"  | LocalDateTime.now().plusDays(3) | LocalDateTime.now().plusDays(4) | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(2)
    }

    @Unroll
    def "create enrollment and violate shifts do not overlap invariant: #scenario"() {
        given:
        activity.getEnrollments() >> []
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrolmentDto.motivation = ENROLLMENT_MOTIVATION_1

        and:
        def shift1 = mockShift(activity)
        shift1.getStartTime() >> s1Start
        shift1.getEndTime() >> s1End

        def shift2 = mockShift(activity)
        shift2.getStartTime() >> s2Start
        shift2.getEndTime() >> s2End

        when:
        new Enrollment(volunteer, [shift1, shift2], enrolmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_OVERLAP

        where:
        scenario                 | s1Start                         | s1End                           | s2Start                         | s2End
        "partial overlap"        | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(3) | LocalDateTime.now().plusDays(2) | LocalDateTime.now().plusDays(4)
        "shift 2 inside shift 1" | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(4) | LocalDateTime.now().plusDays(2) | LocalDateTime.now().plusDays(3)
        "shift 1 inside shift 2" | LocalDateTime.now().plusDays(2) | LocalDateTime.now().plusDays(3) | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(4)
        "exact same times"       | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(2) | LocalDateTime.now().plusDays(1) | LocalDateTime.now().plusDays(2)
    }
    
    def "enrollment dto evaluates isParticipating to true when volunteer has a participation in shifts"() {
        given: "independent and strictly defined mocks"
        def testEnrollment = Mock(Enrollment)
        def testVolunteer = Mock(Volunteer)
        def testActivity = Mock(Activity)
        def testShift = Mock(Shift)
        def testParticipation = Mock(Participation)
        
        and: "volunteer setup"
        _ * testVolunteer.getId() >> 100
        _ * testVolunteer.getName() >> "John Doe"
        _ * testVolunteer.getRole() >> User.Role.VOLUNTEER
        
        and: "activity setup"
        _ * testActivity.getId() >> 10
        
        and: "enrollment setup"
        _ * testEnrollment.getId() >> 1
        _ * testEnrollment.getActivity() >> testActivity
        _ * testEnrollment.getVolunteer() >> testVolunteer
        _ * testEnrollment.getMotivation() >> "Helping out"
        _ * testEnrollment.getEnrollmentDateTime() >> LocalDateTime.now()
        _ * testEnrollment.getShifts() >> [testShift]

        and: "shift setup"
        _ * testShift.getId() >> 99
        _ * testShift.getActivity() >> testActivity
        _ * testShift.getStartTime() >> LocalDateTime.now().plusDays(1)
        _ * testShift.getEndTime() >> LocalDateTime.now().plusDays(2)
        _ * testShift.getParticipantsLimit() >> 5
        _ * testShift.getLocation() >> "Campus"
        _ * testShift.getParticipations() >> [testParticipation]
        _ * testShift.getEnrollments() >> []

        and: "participation setup (Matches enrollment volunteer)"
        _ * testParticipation.getId() >> 55
        _ * testParticipation.getShift() >> testShift
        _ * testParticipation.getActivity() >> testActivity
        _ * testParticipation.getVolunteer() >> testVolunteer 
        _ * testParticipation.getAcceptanceDate() >> LocalDateTime.now()

        when: "creating the DTO"
        def dto = new EnrollmentDto(testEnrollment)

        then: "isParticipating evaluates to true"
        dto.isParticipating == true
    }

    def "enrollment dto evaluates isParticipating to false when shift participations belong to other volunteers"() {
        given: "independent and strictly defined mocks"
        def testEnrollment = Mock(Enrollment)
        def testVolunteer = Mock(Volunteer)
        def otherVolunteer = Mock(Volunteer)
        def testActivity = Mock(Activity)
        def testShift = Mock(Shift)
        def testParticipation = Mock(Participation)
        
        and: "volunteer setups"
        _ * testVolunteer.getId() >> 100
        _ * testVolunteer.getName() >> "John Doe"
        
        _ * otherVolunteer.getId() >> 999
        _ * otherVolunteer.getRole() >> User.Role.VOLUNTEER
        
        and: "activity setup"
        _ * testActivity.getId() >> 10
        
        and: "enrollment setup"
        _ * testEnrollment.getId() >> 1
        _ * testEnrollment.getActivity() >> testActivity
        _ * testEnrollment.getVolunteer() >> testVolunteer
        _ * testEnrollment.getMotivation() >> "Helping out"
        _ * testEnrollment.getEnrollmentDateTime() >> LocalDateTime.now()
        _ * testEnrollment.getShifts() >> [testShift]

        and: "shift setup"
        _ * testShift.getId() >> 99
        _ * testShift.getActivity() >> testActivity
        _ * testShift.getStartTime() >> LocalDateTime.now().plusDays(1)
        _ * testShift.getEndTime() >> LocalDateTime.now().plusDays(2)
        _ * testShift.getParticipantsLimit() >> 5
        _ * testShift.getLocation() >> "Campus"
        _ * testShift.getParticipations() >> [testParticipation]
        _ * testShift.getEnrollments() >> []

        and: "participation setup (Different volunteer)"
        _ * testParticipation.getId() >> 55
        _ * testParticipation.getShift() >> testShift
        _ * testParticipation.getActivity() >> testActivity
        _ * testParticipation.getVolunteer() >> otherVolunteer
        _ * testParticipation.getAcceptanceDate() >> LocalDateTime.now()

        when: "creating the DTO"
        def dto = new EnrollmentDto(testEnrollment)

        then: "isParticipating safely evaluates to false"
        dto.isParticipating == false
    }
    
    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}