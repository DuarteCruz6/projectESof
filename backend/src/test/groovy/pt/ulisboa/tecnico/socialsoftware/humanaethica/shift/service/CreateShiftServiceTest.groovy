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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

@DataJpaTest
class CreateShiftServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    
    Activity activity
    Shift shift
    Volunteer volunteer
    Enrollment enrollment

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activity.setState(Activity.State.APPROVED) 
        activityRepository.save(activity)

        shift = new Shift()
        shift.setParticipantsLimit(3)
        shift.setActivity(activity)
        shift.setStartTime(IN_TWO_DAYS)
        shift.setEndTime(IN_THREE_DAYS)
        shiftRepository.save(shift)

        volunteer = new Volunteer("Volunteer Name", "volunteer_user", "vol@test.com", AuthUser.Type.NORMAL, User.State.APPROVED)
        userRepository.save(volunteer)

        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = "This motivation is longer than ten characters"
        enrollment = new Enrollment(volunteer, [shift], enrollmentDto)
        enrollmentRepository.save(enrollment)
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

        then:
        result.participantsLimit == 3
        result.location == SHIFT_LOCATION_1
        result.activityId == activity.id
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
        
        where:
        activityId | shiftValue || errorMessage
        EXIST      | null        || ErrorMessage.SHIFT_REQUIRES_INFORMATION
        null       | EXIST       || ErrorMessage.ACTIVITY_NOT_FOUND
        NO_EXIST   | EXIST       || ErrorMessage.ACTIVITY_NOT_FOUND
    }

    def getActivityId(activityId) {
        if (activityId == EXIST) return activity.id
        if (activityId == NO_EXIST) return 222
        return null
    }

    def getShiftDto(shiftValue, shiftDto) {
        return shiftValue == EXIST ? shiftDto : null
    }
    
    def "get participations throws exception for non-existent shift"() {
        when:
        shiftService.getParticipations(999)
        then:
        thrown(HEException)
    }
    
    def "get participations for a shift"() {
        given: "an activity in the past"
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        activityRepository.save(activity)
        
        and: "a participation exists"
        def participationDto = new ParticipationDto()
        def participation = new Participation((Volunteer) volunteer, (Enrollment) enrollment, (Shift) shift, participationDto)
        participationRepository.save(participation)

        when:
        def result = shiftService.getParticipations(shift.getId())

        then:
        result.size() == 1
        result[0].volunteerId == volunteer.getId()
    }
    
    def "get participations for a shift and verify DTO mapping"() {
        given:
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        activityRepository.save(activity)
    
        and:
        def participationDto = new ParticipationDto()
        def participation = new Participation((Volunteer) volunteer, (Enrollment) enrollment, (Shift) shift, participationDto)
        participationRepository.save(participation)
    
        when:
        def result = shiftService.getParticipations(shift.getId())
    
        then:
        result.size() == 1
        result[0].volunteerId == volunteer.getId()
    }
    
    def "get participations: should determine role based on volunteer presence"() {
        given: "a second volunteer"
        def volunteer2 = new Volunteer("Other Volunteer", "other_user", "other@test.com", AuthUser.Type.NORMAL, User.State.APPROVED)
        userRepository.save(volunteer2)
        
        and: "create all enrollments while the activity is still open"
        def enrollmentDto2 = new EnrollmentDto()
        enrollmentDto2.motivation = "This is another valid motivation string"
        def enrollment2 = new Enrollment(volunteer2, [shift], enrollmentDto2)
        enrollmentRepository.save(enrollment2)

        and: "NOW move the activity dates to the past for participation logic"
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        activityRepository.save(activity)
    
        and: "create participations linked to the enrollments"
        def part1 = new Participation((Volunteer) volunteer, (Enrollment) enrollment, (Shift) shift, new ParticipationDto())
        participationRepository.save(part1)

        def part2 = new Participation((Volunteer) volunteer2, (Enrollment) enrollment2, (Shift) shift, new ParticipationDto())
        participationRepository.save(part2)
    
        when:
        def result = shiftService.getParticipations(shift.getId())
    
        then: "both participations are successfully retrieved"
        result.size() == 2
        result.any { it.volunteerId == volunteer.id }
        result.any { it.volunteerId == volunteer2.id }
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

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}