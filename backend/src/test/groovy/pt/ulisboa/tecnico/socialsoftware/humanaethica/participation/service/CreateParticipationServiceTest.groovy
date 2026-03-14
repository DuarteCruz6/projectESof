package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateParticipationServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    def volunteer
    def member
    def activity
    def shift
    def enrollment

    def setup() {
        def institution = institutionService.getDemoInstitution()
        
        def volunteerDto = authUserService.loginDemoVolunteerAuth().getUser()
        volunteer = userRepository.findById(volunteerDto.getId()).get() as Volunteer
            
        def memberDto = authUserService.loginDemoMemberAuth().getUser()
        member = userRepository.findById(memberDto.getId()).get()
    
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)
        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
        
        def shiftDtoReq = createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, 3, SHIFT_LOCATION_1, activity)
        def createdShiftDto = shiftService.createShift(activity.id, shiftDtoReq)
        shift = shiftRepository.findById(createdShiftDto.getId()).get()
    
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollment = new Enrollment(volunteer, [shift], enrollmentDto)
        enrollmentRepository.save(enrollment)
        
        activity.setApplicationDeadline(NOW.minusDays(5))
        activity.setStartingDate(NOW.minusDays(4))
        activity.setEndingDate(NOW.minusDays(2))
        
        shift.setStartTime(NOW.minusDays(3))
        shift.setEndTime(NOW.minusDays(2))
    
        shiftRepository.save(shift)
        activityRepository.save(activity)
    }

    def 'create participation as member' () {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id

        when:
        def result = participationService.createParticipation(shift.id, enrollment.id, participationDto)

        then:
        result.memberRating == 5
        result.memberReview == MEMBER_REVIEW
        and:
        participationRepository.findAll().size() == 1
        def storedParticipation = participationRepository.findAll().get(0)
        storedParticipation.memberRating == 5
        storedParticipation.memberReview == MEMBER_REVIEW
        storedParticipation.acceptanceDate.isBefore(LocalDateTime.now())
        storedParticipation.activity.id == activity.id
        storedParticipation.volunteer.id == volunteer.id
        storedParticipation.enrollment.id == enrollment.id
    }

    @Unroll
    def 'invalid arguments: volunteerId=#volunteerId | enrollmentId=#enrollmentId | shiftValue=#shiftValue'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = getVolunteerId(volunteerId)

        when:
        participationService.createParticipation(getShiftId(shiftValue), getEnrollmentId(enrollmentId), getParticipationDto(participationValue, participationDto))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        volunteerId | enrollmentId | shiftValue | participationValue || errorMessage
        null        | EXIST        | EXIST      | EXIST              || ErrorMessage.USER_NOT_FOUND
        NO_EXIST    | EXIST        | EXIST      | EXIST              || ErrorMessage.USER_NOT_FOUND
        EXIST       | null         | EXIST      | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        EXIST       | NO_EXIST     | EXIST      | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        EXIST       | EXIST        | null       | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST       | EXIST        | NO_EXIST   | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST       | EXIST        | EXIST      | null               || ErrorMessage.PARTICIPATION_REQUIRES_INFORMATION
    }
    
    def 'create participation and violate shift belongs to activity invariant'() {
        given: "a valid dto"
        def dto = new ParticipationDto()
        dto.setVolunteerId(volunteer.getId())

        and: "a second activity with its own shift and enrollment"
        def activityDto2 = createActivityDto(ACTIVITY_NAME_2, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)
        def differentActivity = new Activity(activityDto2, activity.getInstitution(), new ArrayList<>())
        activityRepository.save(differentActivity)

        def shiftDto2 = createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, 3, SHIFT_LOCATION_1, differentActivity)
        def createdShiftDto2 = shiftService.createShift(differentActivity.id, shiftDto2)
        def differentShift = shiftRepository.findById(createdShiftDto2.getId()).get()
        
        def differentEnrollmentDto = new EnrollmentDto()
        differentEnrollmentDto.setMotivation(ENROLLMENT_MOTIVATION_1)
        def differentEnrollment = new Enrollment(volunteer, [differentShift], differentEnrollmentDto)
        enrollmentRepository.save(differentEnrollment)

        when: "attempting to create participation with shift from activity1 and enrollment from activity2"
        participationService.createParticipation(shift.id, differentEnrollment.id, dto)

        then: "it throws SHIFT_ACTIVITY_INVALID"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_INVALID
    }
    
    def 'get volunteer participations sorted by acceptance date'() {
        given: "a second activity/shift/enrollment created in the FUTURE"
        def activityDto2 = createActivityDto(ACTIVITY_NAME_2, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)
        def activity2 = new Activity(activityDto2, activity.institution, new ArrayList<>())
        activityRepository.save(activity2)

        def shiftDto2Req = createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, 1, SHIFT_LOCATION_1, activity2)
        def shift2Dto = shiftService.createShift(activity2.id, shiftDto2Req)
        def shift2 = shiftRepository.findById(shift2Dto.getId()).get()
        
        def enrollmentDto2 = new EnrollmentDto()
        enrollmentDto2.setMotivation(ENROLLMENT_MOTIVATION_2)
        def enrollment2 = new Enrollment(volunteer, [shift2], enrollmentDto2)
        enrollmentRepository.save(enrollment2)

        and: "manually move activity2 and shift2 to the PAST"
        activity2.setApplicationDeadline(NOW.minusDays(5))
        activity2.setStartingDate(NOW.minusDays(4))
        activity2.setEndingDate(NOW.minusDays(2))
        shift2.setStartTime(NOW.minusDays(3))
        shift2.setEndTime(NOW.minusDays(2))
        
        shiftRepository.save(shift2)
        activityRepository.save(activity2)

        and: "two participations"
        def dto1 = new ParticipationDto(volunteerId: volunteer.id, volunteerRating: 5, volunteerReview: ASSESSMENT_REVIEW_1)
        def dto2 = new ParticipationDto(volunteerId: volunteer.id, volunteerRating: 4, volunteerReview: ASSESSMENT_REVIEW_2)

        when:
        participationService.createParticipation(shift.id, enrollment.id, dto1)
        participationService.createParticipation(shift2.id, enrollment2.id, dto2)

        and: "manually adjusting acceptance dates for sorting"
        def participations = participationRepository.findAll()
        participations.find { it.shift.id == shift.id }.setAcceptanceDate(LocalDateTime.now())
        participations.find { it.shift.id == shift2.id }.setAcceptanceDate(LocalDateTime.now().minusDays(1))
        participationRepository.saveAll(participations)

        then:
        def result = participationService.getVolunteerParticipations(volunteer.id)
        result.size() == 2
        result.get(0).volunteerRating == 4
    }

    def getEnrollmentId(id) {
        if (id == EXIST) return enrollment.id
        if (id == NO_EXIST) return 999
        return null
    }

    def getShiftId(id) {
        if (id == EXIST) return shift.id
        if (id == NO_EXIST) return 999
        return null
    }

    def getVolunteerId(volunteerId) {
        if (volunteerId == EXIST) return volunteer.id
        if (volunteerId == NO_EXIST) return 999
        return null
    }

    def getParticipationDto(value, participationDto) {
        return value == EXIST ? participationDto : null
    }
    
    @Unroll
    def 'invalid arguments: rating=#rating | review=#review'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.volunteerReview = review
        participationDto.volunteerRating = rating
        participationDto.volunteerId = volunteer.id

        when:
        participationService.createParticipation(shift.id, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        review                              | rating || errorMessage
        "A".repeat(MAX_REVIEW_LENGTH + 1)   | 5      || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        ""                                  | 5      || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        VOLUNTEER_REVIEW                    | -1     || ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
        VOLUNTEER_REVIEW                    | 10     || ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
    }
    
    def 'get volunteer participations throws exception for null user'() {
        when:
        participationService.getVolunteerParticipations(null)
    
        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.USER_NOT_FOUND
    }
    
    def 'create participation with non-existent shift id'() {
        given: "a valid DTO and activity"
        def participationDto = new ParticipationDto()
        participationDto.volunteerReview = MEMBER_REVIEW
        participationDto.volunteerRating = 5
        participationDto.volunteerId = volunteer.id
        
        def nonExistentShiftId = 999
    
        when: "trying to create participation with a non-existent shift"
        participationService.createParticipation(nonExistentShiftId, enrollment.id, participationDto)
    
        then: "a SHIFT_NOT_FOUND error is thrown"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NOT_FOUND
        
        and: "no participation was created"
        participationRepository.findAll().size() == 0
    }
    
    def 'shift null'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.volunteerReview = MEMBER_REVIEW
        participationDto.volunteerRating = 5
        participationDto.volunteerId = volunteer.id

        when:
        participationService.createParticipation(null, enrollment.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NOT_FOUND
        and:
        participationRepository.findAll().size() == 0
    }
    
    def "create participation and violate shift belongs to activity invariant"() {
        given: "a valid dto using the real volunteer from setup()"
        def dto = new ParticipationDto()
        dto.setVolunteerId(volunteer.getId())

        and: "a second, real activity in the database (ONE_DAY_AGO to NOW)"
        def activityDto2 = createActivityDto(ACTIVITY_NAME_2, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW, null)
        def differentActivity = new Activity(activityDto2, activity.getInstitution(), new ArrayList<>())
        activityRepository.save(differentActivity)
        
        def differentShift = createShift(differentActivity, ONE_DAY_AGO, NOW, 5, SHIFT_LOCATION_1)
        
        when: "attempting to create the participation with mismatched shift and enrollment"
        participationService.createParticipation(differentShift.getId(), enrollment.id, dto)
        
        then: "it throws the invalid shift/activity exception"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_INVALID
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}