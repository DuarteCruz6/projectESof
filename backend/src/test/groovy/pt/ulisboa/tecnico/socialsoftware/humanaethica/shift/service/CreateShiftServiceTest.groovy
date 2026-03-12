package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

@DataJpaTest
class CreateShiftServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    
    def activity

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activity.setState(Activity.State.APPROVED) 
        activityRepository.save(activity)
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
        shiftRepository.findAll().size() == 1
        def storedShift = shiftRepository.findAll().get(0)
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
        shiftRepository.findAll().size() == 0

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

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}