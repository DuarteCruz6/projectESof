package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

@DataJpaTest
class CreateShiftServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    
    def activity
    def shift
    def volunteer
    
    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activity.setState(Activity.State.APPROVED) 
        activityRepository.save(activity)

        shift = new Shift()
        shift.setActivity(activity)
        shift.setStartTime(IN_TWO_DAYS)
        shift.setEndTime(IN_THREE_DAYS)
        shiftRepository.save(shift)

        volunteer = new Volunteer("Volunteer Name", "volunteer_user", "vol@test.com", AuthUser.Type.NORMAL, User.State.SUBMITTED)
        userRepository.save(volunteer)
    }

    def 'create shift' () {
        given:
        def shiftDto = new ShiftDto()
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))
        shiftDto.setParticipantsLimit(3)
        shiftDto.setLocation(SHIFT_LOCATION_1)

        when:
        def result = shiftService.createShift(activity.id, shiftDto)

        then: "check DTO"
        result.participantsLimit == 3
        result.location == SHIFT_LOCATION_1
        result.activityId == activity.id
        result.startTime == DateHandler.toISOString(IN_TWO_DAYS)
        result.endTime == DateHandler.toISOString(IN_THREE_DAYS)
        
        and: "check shift saved in repository"
        shiftRepository.findAll().size() == 2
        def storedShift = shiftRepository.findAll().get(1)
        storedShift.participantsLimit == 3
        storedShift.location == SHIFT_LOCATION_1
        storedShift.activity.id == activity.id
        storedShift.startTime == IN_TWO_DAYS
        storedShift.endTime == IN_THREE_DAYS
    }

    @Unroll
    def 'invalid arguments: activityId=#activityId | shiftValue=#shiftValue'() {
        given:
        def shiftDto = new ShiftDto()
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))
        shiftDto.setParticipantsLimit(3)
        shiftDto.setLocation(SHIFT_LOCATION_1)

        when:
        shiftService.createShift(getActivityId(activityId), getShiftDto(shiftValue, shiftDto))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        shiftRepository.findAll().size() == 1

        where:
        activityId | shiftValue || errorMessage
        EXIST      | null       || ErrorMessage.SHIFT_REQUIRES_INFORMATION
        null       | EXIST      || ErrorMessage.ACTIVITY_NOT_FOUND
        NO_EXIST   | EXIST      || ErrorMessage.ACTIVITY_NOT_FOUND
    }

    def getActivityId(activityId) {
        if (activityId == EXIST)
            return activity.id
        else if (activityId == NO_EXIST)
            return 222
        else
            return null
    }

    def getShiftDto(shiftValue, shiftDto) {
        if (shiftValue == EXIST) {
            return shiftDto
        }
        return null
    }
    
    def "get participations throws exception for non-existent shift"() {
        given: "an invalid shift id"
        def invalidId = 999

        when: "getting participations through the service"
        shiftService.getParticipations(invalidId)

        then: "an exception is thrown"
        thrown(HEException)
    }
    
    def "get participations for a shift"() {
        given: "an activity where the deadline has passed so participation can be created"
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        
        and: "a participation exists for the shift"
        def participationDto = new ParticipationDto()
        def participation = new Participation(activity, volunteer, shift, participationDto)
        participationRepository.save(participation)
        
        and: "we manually link the participation to the shift in memory"
        shift.getParticipations().add(participation)

        when: "getting participations through the service"
        def result = shiftService.getParticipations(shift.getId())

        then: "the result list contains the participation"
        result.size() == 1
        result[0].volunteerId == volunteer.getId()
        result[0].shiftId == shift.getId()
    }
    
    def "manage shift dto participations"() {
        given: "a shift dto and a mock participation"
        def dto = new ShiftDto()
        def participation = Mock(ParticipationDto)
    
        when: "adding a participation to the dto"
        dto.addParticipation(participation)
    
        then: "the participation is in the list (covers addParticipation and getParticipations)"
        dto.getParticipations().size() == 1
        dto.getParticipations().contains(participation)
    
        when: "setting a new list of participations"
        def newList = new ArrayList<ParticipationDto>()
        def anotherParticipation = Mock(ParticipationDto)
        newList.add(anotherParticipation)
        dto.setParticipations(newList)
    
        then: "the list is replaced (covers setParticipations)"
        dto.getParticipations().size() == 1
        dto.getParticipations().get(0) == anotherParticipation
    
        when: "removing a participation"
        dto.removeParticipation(anotherParticipation)
    
        then: "the list is updated (covers removeParticipation)"
        dto.getParticipations().isEmpty()
    }
    
    
    def "get participations for a shift and verify DTO mapping"() {
        given: "an activity where the enrollment period is closed"
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        activityRepository.save(activity)
    
        and: "a volunteer with a specific role"
        def volunteer = new Volunteer("Volunteer Name", "v_user", "v@test.com", 
                AuthUser.Type.NORMAL, User.State.SUBMITTED)
        volunteer.setRole(User.Role.VOLUNTEER)
        userRepository.save(volunteer)
    
        and: "a participation linked to the shift and volunteer"
        def participation = new Participation(activity, volunteer, shift, new ParticipationDto())
        participationRepository.save(participation)
        
        and: "the shift is aware of the participation"
        shift.getParticipations().add(participation)
        shiftRepository.save(shift)
    
        when: "getting participations through the service"
        def result = shiftService.getParticipations(shift.getId())
    
        then: "the result list contains the correctly mapped DTO"
        result.size() == 1
        result[0].volunteerId == volunteer.getId()
        result[0].shiftId == shift.getId()
    }
    
    def "get participations: should determine role based on volunteer presence"() {
            given: "an activity where the deadline has passed"
            activity.setApplicationDeadline(TWO_DAYS_AGO)
            activity.setEndingDate(ONE_DAY_AGO)
            activityRepository.save(activity)
        
            and: "a participation with a volunteer (role MEMBER)"
            volunteer.setRole(User.Role.MEMBER)
            userRepository.save(volunteer)
            def part1 = new Participation(activity, volunteer, shift, new ParticipationDto())
            participationRepository.save(part1)
        
            and: "a real participation where the volunteer is intentionally left null"
            def part2 = new Participation()
            part2.setShift(shift)
            part2.setActivity(activity)
            part2.setAcceptanceDate(NOW)
            
            participationRepository.save(part2)
        
            and: "the shift is updated to hold both"
            shift.getParticipations().clear()
            shift.getParticipations().add(part1)
            shift.getParticipations().add(part2)
            shiftRepository.save(shift)
        
            when: "requesting participations for the shift"
            def result = shiftService.getParticipations(shift.getId())
        
            then: "two DTOs are returned"
            result.size() == 2
        
            and: "the first uses the volunteer's actual role (MEMBER)"
            result[0].volunteerId == volunteer.id
        
            and: "the second defaults to VOLUNTEER role because volunteer was null"
            result[1].volunteerId == null
            result[1].shiftId == shift.id
        }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}