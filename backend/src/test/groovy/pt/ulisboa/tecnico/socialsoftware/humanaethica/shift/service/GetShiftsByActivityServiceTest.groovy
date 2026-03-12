package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@DataJpaTest
class GetShiftsByActivityServiceTest extends SpockTest {
    def activity
    def otherActivity

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)
    }

    def "get two shifts of the same activity"() {
        given:
        createShift(activity, IN_TWO_DAYS, IN_THREE_DAYS, 2, SHIFT_LOCATION_1)
        createShift(activity, IN_TWO_DAYS, IN_THREE_DAYS, 3, SHIFT_LOCATION_2)

        when:
        def shifts = shiftService.getShiftsByActivity(activity.id)

        then:
        shifts.size() == 2
        shifts.get(0).location == SHIFT_LOCATION_1
        shifts.get(1).location == SHIFT_LOCATION_2
    }

    def "get one shift of an activity when other activity also has shifts"() {
        given:
        createShift(activity, IN_TWO_DAYS, IN_THREE_DAYS, 2, SHIFT_LOCATION_1)
        createShift(otherActivity, IN_TWO_DAYS, IN_THREE_DAYS, 3, SHIFT_LOCATION_2)

        when:
        def shifts = shiftService.getShiftsByActivity(activity.id)

        then:
        shifts.size() == 1
        shifts.get(0).location == SHIFT_LOCATION_1
    }

    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        shiftService.getShiftsByActivity(activityId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        activityId || errorMessage
        null       || ErrorMessage.ACTIVITY_NOT_FOUND
        222        || ErrorMessage.ACTIVITY_NOT_FOUND
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}

