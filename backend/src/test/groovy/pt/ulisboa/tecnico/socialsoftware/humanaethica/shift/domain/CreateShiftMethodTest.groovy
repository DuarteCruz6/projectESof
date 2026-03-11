package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@DataJpaTest
class CreateShiftMethodTest extends SpockTest {
    
    Activity activity = Mock()
    def shiftDto

    def setup() {
        given: "shift info"
        shiftDto = new ShiftDto()
        shiftDto.setStartTime(DateHandler.toISOString(IN_TWO_DAYS))
        shiftDto.setEndTime(DateHandler.toISOString(IN_THREE_DAYS))
        shiftDto.setParticipantsLimit(15)
        shiftDto.setLocation(SHIFT_LOCATION_1)
    }

    def "create shift"() {
        when:
        def result = new Shift(activity, shiftDto)

        then: "checks result"
        result.startTime == IN_TWO_DAYS
        result.endTime == IN_THREE_DAYS
        result.participantsLimit == 15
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
        shift.setParticipantsLimit(10)
        shift.setLocation(SHIFT_LOCATION_2)
        
        and: "a real activity to cover its internal list methods"
        def realActivity = new Activity()
        realActivity.@id = 100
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
        result.participantsLimit == 10
        result.location == SHIFT_LOCATION_2
        result.activityId == 100
        
        when: "explicit DTO setters are used"
        result.setId(99)
        result.setActivityId(101)
        
        then: "explicit getters return the updated values"
        result.getId() == 99
        result.getActivityId() == 101
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}