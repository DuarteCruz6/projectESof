package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.ShiftService
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import spock.lang.Unroll

@DataJpaTest
class DeleteParticipationServiceTest extends SpockTest {
    public static final String FIRST_PARTICIPATION = 'first'
    public static final String SECOND_PARTICIPATION = 'second'
    public static final Integer FIRST_PARTICIPATION_RATING = 5
    public static final Integer SECOND_PARTICIPATION_RATING = 2
    
    def activity
    def participation
    def firstParticipation
    def volunteer
    def shift
    def secondParticipation
    def enrollment

    def setup() {
        def institution = institutionService.getDemoInstitution()
        
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)
        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
        
        volunteer = createVolunteer(USER_1_NAME, USER_1_PASSWORD, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        
        def shiftDto = createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, 3, SHIFT_LOCATION_1, activity)
        def createdShiftDto = shiftService.createShift(activity.id, shiftDto)
        shift = shiftRepository.findById(createdShiftDto.id).get()
    
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.setMotivation(ENROLLMENT_MOTIVATION_1)
        enrollment = new Enrollment(volunteer, [shift], enrollmentDto)
        enrollmentRepository.save(enrollment)
    
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setStartingDate(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        shift.setStartTime(TWO_DAYS_AGO)
        shift.setEndTime(ONE_DAY_AGO)
        shiftRepository.save(shift)
        activityRepository.save(activity)
        
        def participationDto = new ParticipationDto()
        participationDto.volunteerRating = 5
        participationDto.volunteerReview = VOLUNTEER_REVIEW
        participationDto.volunteerId = volunteer.id
    
        participation = createParticipation(volunteer, enrollment, shift, participationDto)
    }

    def 'delete participation'() {
        given:
        firstParticipation = participationRepository.findAll().get(0)

        when:
        participationService.deleteParticipation(firstParticipation.id)

        then: "the participation was deleted"
        participationRepository.findAll().size() == 0
    }

    @Unroll
    def 'two participations exist and one is deleted: participationId=#participationId | deletedRating=#deletedRating | remainingRating=#remainingRating '() {
        given:
        def volunteer2 = createVolunteer(USER_2_NAME, USER_2_PASSWORD, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        
        activity.setApplicationDeadline(IN_ONE_DAY)
        activityRepository.save(activity)

        def enrollmentDto2 = new EnrollmentDto()
        enrollmentDto2.setMotivation(ENROLLMENT_MOTIVATION_1)
        def enrollment2 = new Enrollment(volunteer2, [shift], enrollmentDto2)
        enrollmentRepository.save(enrollment2)

        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activityRepository.save(activity)

        def participationDto2 = new ParticipationDto()
        participationDto2.volunteerRating = 2
        participationDto2.volunteerReview = VOLUNTEER_REVIEW
        participationDto2.volunteerId = volunteer2.id
        
        createParticipation(volunteer2, enrollment2, shift, participationDto2)
        
        firstParticipation = participationRepository.findAll().find { it.volunteer.id == volunteer.id }
        secondParticipation = participationRepository.findAll().find { it.volunteer.id == volunteer2.id }

        when:
        def result = participationService.deleteParticipation(getFirstOrSecondParticipation(participationId))

        then: "the participation was deleted"
        participationRepository.findAll().size() == 1
        result.volunteerRating == deletedRating
        def remainingParticipation = participationRepository.findAll().get(0)
        remainingParticipation.volunteerRating == remainingRating

        where:
        participationId       || deletedRating                || remainingRating
        FIRST_PARTICIPATION   || FIRST_PARTICIPATION_RATING   || SECOND_PARTICIPATION_RATING
        SECOND_PARTICIPATION  || SECOND_PARTICIPATION_RATING  || FIRST_PARTICIPATION_RATING
    }

    def getFirstOrSecondParticipation(participationId){
        if (participationId == FIRST_PARTICIPATION)
            return firstParticipation.id
        else if (participationId == SECOND_PARTICIPATION)
            return secondParticipation.id
        return null
    }

    def 'two participation exist and are both deleted'() {
        given:
        def volunteer2 = createVolunteer(USER_2_NAME, USER_2_PASSWORD, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        
        activity.setApplicationDeadline(IN_ONE_DAY)
        activityRepository.save(activity)

        def enrollmentDto2 = new EnrollmentDto()
        enrollmentDto2.setMotivation(ENROLLMENT_MOTIVATION_1)
        def enrollment2 = new Enrollment(volunteer2, [shift], enrollmentDto2)
        enrollmentRepository.save(enrollment2)

        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activityRepository.save(activity)

        def participationDto2 = new ParticipationDto()
        participationDto2.volunteerRating = 2
        participationDto2.volunteerReview = VOLUNTEER_REVIEW
        participationDto2.volunteerId = volunteer2.id
        
        createParticipation(volunteer2, enrollment2, shift, participationDto2)
        
        firstParticipation = participationRepository.findAll().find { it.volunteer.id == volunteer.id }
        secondParticipation = participationRepository.findAll().find { it.volunteer.id == volunteer2.id }

        when:
        participationService.deleteParticipation(firstParticipation.id)
        participationService.deleteParticipation(secondParticipation.id)

        then: "are the participation were deleted"
        participationRepository.findAll().size() == 0
    }

    @Unroll
    def 'invalid arguments: participationId:#participationId'() {
        when:
        participationService.deleteParticipation(participationId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and: "the participation is in the database"
        participationRepository.findAll().size() == 1

        where:
        participationId     ||      errorMessage
                null        ||      ErrorMessage.PARTICIPATION_NOT_FOUND
                222         ||      ErrorMessage.PARTICIPATION_NOT_FOUND
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}