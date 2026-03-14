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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class UpdateVolunteerRatingParticipationServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    def activity
    def participation
    def volunteer
    def member
    def shift
    def enrollment

    def setup() {
        def institution = institutionService.getDemoInstitution()
    
        def volunteerDto = authUserService.loginDemoVolunteerAuth().getUser()
        volunteer = userRepository.findById(volunteerDto.getId()).get() as Volunteer
        
        def memberDto = authUserService.loginDemoMemberAuth().getUser()
        member = userRepository.findById(memberDto.getId()).get()
    
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)
    
        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
        
        def shiftDtoReq = createShiftDto(IN_TWO_DAYS, IN_THREE_DAYS, 3, SHIFT_LOCATION_1, activity)
        def createdShiftDto = shiftService.createShift(activity.id, shiftDtoReq)
        shift = shiftRepository.findById(createdShiftDto.getId()).get()
        
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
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
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id
        
        def participationResultDto = participationService.createParticipation(shift.id, enrollment.id, participationDto)
        participation = participationRepository.findById(participationResultDto.getId()).get()
    }

    def 'volunteer updates a participation' () {
        given:
        def updatedParticipationDto = new ParticipationDto()
        updatedParticipationDto.volunteerReview = VOLUNTEER_REVIEW
        updatedParticipationDto.volunteerRating = 3
        updatedParticipationDto.volunteerId = volunteer.getId()

        when:
        def result = participationService.volunteerRating(participation.id, updatedParticipationDto)

        then: "the returned data is correct"
        result.volunteerRating == 3
        result.volunteerReview == VOLUNTEER_REVIEW
        and: "the participation is stored"
        participationRepository.findAll().size() == 1
        and: "contains the correct data"
        def storedParticipation = participationRepository.findAll().get(0)
        storedParticipation.volunteerRating == 3
        storedParticipation.volunteerReview == VOLUNTEER_REVIEW
        storedParticipation.acceptanceDate.isBefore(LocalDateTime.now())
        storedParticipation.activity.id == activity.id
        storedParticipation.volunteer.id == volunteer.id
        storedParticipation.enrollment.id == enrollment.id

    }

    @Unroll
    def 'invalid arguments: rating=#rating | review=#review |participationId=#participationId'() {
        given:
        def updatedParticipationDto = new ParticipationDto()
        updatedParticipationDto.volunteerRating = rating
        updatedParticipationDto.volunteerReview = review

        when:
        participationService.volunteerRating(getParticipationId(participationId), updatedParticipationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and: "the participation remains in the database"
        participationRepository.findAll().size() == 1

        where:
        rating          | participationId   | review          || errorMessage
        -2              | EXIST             | VOLUNTEER_REVIEW|| ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
        3               | null              | VOLUNTEER_REVIEW|| ErrorMessage.PARTICIPATION_NOT_FOUND
        3               | NO_EXIST          | VOLUNTEER_REVIEW|| ErrorMessage.PARTICIPATION_NOT_FOUND
        3               | EXIST             | ""              || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        3               | EXIST             | "a".repeat(110) || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

    }

    def getParticipationId(participationId){
        if (participationId == EXIST)
            return participation.id
        else if (participationId == NO_EXIST)
            return 222
        return null
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}