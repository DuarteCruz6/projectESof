package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.ShiftService
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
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



    def setup() {
        def institution = institutionService.getDemoInstitution()
        volunteer = authUserService.loginDemoVolunteerAuth().getUser()
        member = authUserService.loginDemoMemberAuth().getUser()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
        
        def shiftDto = createShiftDto(ONE_DAY_AGO, NOW, 3, SHIFT_LOCATION_1, activity)
        shift = shiftService.createShift(activity.id, shiftDto)
    }

    def 'create participation as member' () {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = volunteer.id

        when:
        def result = participationService.createParticipation(activity.id, shift.id, participationDto)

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
    }


    @Unroll
    def 'invalid arguments: volunteerId=#volunteerId | activityId=#activityId'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerId = getVolunteerId(volunteerId)

        when:
        participationService.createParticipation(getActivityId(activityId), shift.id, getParticipationDto(participationValue,participationDto))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        volunteerId | activityId | participationValue || errorMessage
        null        | EXIST      | EXIST              || ErrorMessage.USER_NOT_FOUND
        NO_EXIST    | EXIST      | EXIST              || ErrorMessage.USER_NOT_FOUND
        EXIST       | null       | EXIST              || ErrorMessage.ACTIVITY_NOT_FOUND
        EXIST       | NO_EXIST   | EXIST              || ErrorMessage.ACTIVITY_NOT_FOUND
        EXIST       | EXIST      | null               || ErrorMessage.PARTICIPATION_REQUIRES_INFORMATION
    }

    @Unroll
    def 'invalid arguments: rating=#rating | review=#review'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.volunteerReview = review
        participationDto.volunteerRating = rating
        participationDto.volunteerId = volunteer.id

        when:
        participationService.createParticipation(activity.id, shift.id, participationDto)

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

    def getVolunteerId(volunteerId) {
        if (volunteerId == EXIST)
            return volunteer.id
        else if (volunteerId == NO_EXIST)
            return 222
        else
            return null
    }

    def getActivityId(activityId) {
        if (activityId == EXIST)
            return activity.id
        else if (activityId == NO_EXIST)
            return 222
        else
            return null
    }

    def getParticipationDto(value, participationDto) {
        if (value == EXIST) {
            return participationDto
        }
        return null
    }
    
    def 'get volunteer participations sorted by acceptance date'() {
        given: "a second activity with its own shift"
        def activityDto2 = createActivityDto(ACTIVITY_NAME_2, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW, null)
        def activity2 = new Activity(activityDto2, activity.institution, new ArrayList<>())
        activityRepository.save(activity2)
    
        def shiftDto2 = createShiftDto(ONE_DAY_AGO, NOW, 1, SHIFT_LOCATION_1, activity2)
        def shift2 = shiftService.createShift(activity2.id, shiftDto2)
    
        and: "two participations for the SAME volunteer in DIFFERENT activities"
        def dto1 = new ParticipationDto()
        dto1.volunteerId = volunteer.id
        dto1.volunteerRating = 5
        dto1.volunteerReview = ASSESSMENT_REVIEW_1
    
        def dto2 = new ParticipationDto()
        dto2.volunteerId = volunteer.id
        dto2.volunteerRating = 4
        dto2.volunteerReview = ASSESSMENT_REVIEW_2
    
        when: "creating the participations"
        participationService.createParticipation(activity.id, shift.id, dto1)
        participationService.createParticipation(activity2.id, shift2.id, dto2)
    
        and: "manually adjusting acceptance dates to verify sorting"
        def participations = participationRepository.findAll()
        participations.find { it.activity.id == activity.id }.setAcceptanceDate(LocalDateTime.now())
        participations.find { it.activity.id == activity2.id }.setAcceptanceDate(LocalDateTime.now().minusDays(1))
        participationRepository.saveAll(participations)
    
        then: "retrieving history returns the earlier acceptance date first"
        def result = participationService.getVolunteerParticipations(volunteer.id)
        
        result.size() == 2
        result.get(0).volunteerRating == 4
        result.get(1).volunteerRating == 5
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
        participationService.createParticipation(activity.id, nonExistentShiftId, participationDto)
    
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
        participationService.createParticipation(activity.id, null, participationDto)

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

        and: "a second, real activity in the database"
        def activityDto2 = createActivityDto(ACTIVITY_NAME_2, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW, null)
        def differentActivity = new Activity(activityDto2, activity.getInstitution(), new ArrayList<>())
        activityRepository.save(differentActivity)

        when: "attempting to create the participation"
        participationService.createParticipation(differentActivity.getId(), shift.getId(), dto)

        then: "it throws the invalid shift/activity exception"
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_INVALID
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
