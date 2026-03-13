package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import spock.lang.Unroll
import java.time.LocalDateTime

@DataJpaTest
class UpdateEnrollmentServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    def enrollment
    def activity
    def volunteer
    def shift

    def setup() {
        def institution = institutionService.getDemoInstitution()

        given: "activity info"
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 2, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)
        and: "an activity"
        activity = new Activity(activityDto, institution, new ArrayList<>())
        activity.setState(Activity.State.APPROVED)
        activityRepository.save(activity)
        
        and: "a volunteer"
        volunteer = createVolunteer(USER_1_NAME, USER_1_PASSWORD, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        
        and: "a shift"
        shift = createShift(activity, IN_TWO_DAYS, IN_THREE_DAYS, 2, SHIFT_LOCATION_1)

        and: "an enrollment manually created to pass the new invariants"
        def dto = new EnrollmentDto()
        dto.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollment = new Enrollment(activity, volunteer, List.of(shift), dto)
        enrollmentRepository.save(enrollment)
    }

    def 'update enrollment' () {
        given: "an enrollment dto"
        def editedEnrollmentDto = new EnrollmentDto()
        editedEnrollmentDto.motivation = ENROLLMENT_MOTIVATION_2
        editedEnrollmentDto.setShifts(List.of(new ShiftDto(shift)))

        when:
        def result = enrollmentService.updateEnrollment(enrollment.id, editedEnrollmentDto)

        then: "the returned data is correct"
        result.motivation == ENROLLMENT_MOTIVATION_2
        and: "the enrollment is stored"
        enrollmentRepository.findAll().size() == 1
        and: "contains the correct data"
        def storedEnrollment = enrollmentRepository.findAll().get(0)
        storedEnrollment.motivation == ENROLLMENT_MOTIVATION_2
        storedEnrollment.enrollmentDateTime.isBefore(LocalDateTime.now())
        storedEnrollment.activity.id == activity.id
        storedEnrollment.volunteer.id == volunteer.id
    }    

    @Unroll
    def 'invalid arguments: motivation=#motivation | enrollmentId=#enrollmentId'() {
        given: "an enrollment dto"
        def editedEnrollmentDto = new EnrollmentDto()
        editedEnrollmentDto.motivation = motivation
        editedEnrollmentDto.setShifts(List.of(new ShiftDto(shift)))

        when:
        enrollmentService.updateEnrollment(getEnrollmentId(enrollmentId), editedEnrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and: "the enrollment is in the database"
        enrollmentRepository.findAll().size() == 1

        where:
        motivation                  | enrollmentId || errorMessage
        null                        | EXIST        || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "  "                        | EXIST        || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        ENROLLMENT_MOTIVATION_1     | null         || ErrorMessage.ENROLLMENT_NOT_FOUND
        ENROLLMENT_MOTIVATION_1     | NO_EXIST     || ErrorMessage.ENROLLMENT_NOT_FOUND
    }

    @Unroll
    def 'update enrollment with invalid shifts array fails: shifts=#shiftsValue'() {
        given: "an enrollment dto with bad shifts array"
        def editedEnrollmentDto = new EnrollmentDto()
        editedEnrollmentDto.motivation = ENROLLMENT_MOTIVATION_2
        editedEnrollmentDto.setShifts(shiftsValue)

        when:
        enrollmentService.updateEnrollment(enrollment.id, editedEnrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        shiftsValue || errorMessage
        null        || ErrorMessage.ENROLLMENT_REQUIRES_SHIFTS
        []          || ErrorMessage.ENROLLMENT_REQUIRES_SHIFTS
    }

    def 'update enrollment with non-existent shift id fails'() {
        given: "an enrollment dto with a fake shift id"
        def editedEnrollmentDto = new EnrollmentDto()
        editedEnrollmentDto.motivation = ENROLLMENT_MOTIVATION_2
        def fakeShiftDto = new ShiftDto()
        fakeShiftDto.setId(999999) 
        editedEnrollmentDto.setShifts(List.of(fakeShiftDto))

        when:
        enrollmentService.updateEnrollment(enrollment.id, editedEnrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NOT_FOUND
    }

    def getEnrollmentId(enrollmentId){
        if(enrollmentId == EXIST)
            return enrollment.id
        else if (enrollmentId == NO_EXIST)
            return 222
        return null
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}