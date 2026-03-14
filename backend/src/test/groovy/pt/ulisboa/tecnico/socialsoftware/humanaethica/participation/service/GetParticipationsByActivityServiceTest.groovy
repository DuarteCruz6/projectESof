package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User

@DataJpaTest
class GetParticipationsByActivityServiceTest extends SpockTest {
    def activity
    def otherActivity
    def participationDto1
    def participationDto2
    def shift

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)
        
        def shiftDto = createShiftDto(ONE_DAY_AGO, NOW, 3, SHIFT_LOCATION_1, activity)
        def createdShiftDto = shiftService.createShift(activity.id, shiftDto)
        shift = shiftRepository.findById(createdShiftDto.id).get()
        
        participationDto1 = new ParticipationDto()
        participationDto1.memberRating = 1
        participationDto1.memberReview = MEMBER_REVIEW
        participationDto2 = new ParticipationDto()
        participationDto2.memberRating = 2
        participationDto2.memberReview = MEMBER_REVIEW
    }

    def "get two participations of the same activity"() {
            given:
            def volunteerOne = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
            def volunteerTwo = createVolunteer(USER_2_NAME, USER_2_USERNAME, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
            
            def enrollmentDto = new EnrollmentDto()
            enrollmentDto.setMotivation(ENROLLMENT_MOTIVATION_1)
    
            and: "temporarily open the activity for enrollment"
            activity.setApplicationDeadline(IN_THREE_DAYS)
            activityRepository.save(activity)
    
            and: "enrollments for each volunteer"
            def enrollment1 = new Enrollment(volunteerOne, [shift], enrollmentDto)
            enrollmentRepository.save(enrollment1)
            def enrollment2 = new Enrollment(volunteerTwo, [shift], enrollmentDto)
            enrollmentRepository.save(enrollment2)
    
            and: "close the activity and END IT for participation/rating logic"
            activity.setApplicationDeadline(TWO_DAYS_AGO)
            activity.setEndingDate(ONE_DAY_AGO)
            activityRepository.save(activity)
    
            and: "participations linked to those enrollments"
            createParticipation(volunteerOne, enrollment1, shift, participationDto1)
            createParticipation(volunteerTwo, enrollment2, shift, participationDto2)
    
            when:
            def participations = participationService.getParticipationsByActivity(activity.id)
    
            then:
            participations.size() == 2
            participations.find { it.memberRating == 1 } != null
            participations.find { it.memberRating == 2 } != null
        }

    def "get one participation of an activity"() {
        given:
        def volunteer = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.setMotivation(ENROLLMENT_MOTIVATION_1)

        and: "a participation in the first activity"
        activity.setApplicationDeadline(IN_THREE_DAYS)
        activityRepository.save(activity)
        
        def enrollment1 = new Enrollment(volunteer, [shift], enrollmentDto)
        enrollmentRepository.save(enrollment1)
        
        activity.setApplicationDeadline(TWO_DAYS_AGO)
        activity.setEndingDate(ONE_DAY_AGO)
        activityRepository.save(activity)
        
        createParticipation(volunteer, enrollment1, shift, participationDto1)

        and: "a participation in a different activity/shift"
        otherActivity.setApplicationDeadline(IN_THREE_DAYS)
        otherActivity.setEndingDate(IN_THREE_DAYS) 
        activityRepository.save(otherActivity)
        
        def otherShiftDto = createShiftDto(IN_ONE_DAY, IN_TWO_DAYS, 3, SHIFT_LOCATION_1, otherActivity)
        def createdOtherShiftDto = shiftService.createShift(otherActivity.id, otherShiftDto)
        def otherShift = shiftRepository.findById(createdOtherShiftDto.id).get()
        
        def enrollment2 = new Enrollment(volunteer, [otherShift], enrollmentDto)
        enrollmentRepository.save(enrollment2)
        
        otherActivity.setApplicationDeadline(TWO_DAYS_AGO)
        otherActivity.setEndingDate(ONE_DAY_AGO)
        activityRepository.save(otherActivity)
        
        createParticipation(volunteer, enrollment2, otherShift, participationDto1)

        when:
        def participations = participationService.getParticipationsByActivity(activity.id)

        then:
        participations.size() == 1
        participations.get(0).memberRating == 1
    }

    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        participationService.getParticipationsByActivity(activityId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        activityId || errorMessage
        null        || ErrorMessage.ACTIVITY_NOT_FOUND
        222         || ErrorMessage.ACTIVITY_NOT_FOUND
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}