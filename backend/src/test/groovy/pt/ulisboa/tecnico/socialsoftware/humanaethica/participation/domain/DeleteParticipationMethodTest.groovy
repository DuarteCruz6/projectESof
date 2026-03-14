package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.dto.ActivityDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.institution.domain.Institution
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.theme.domain.Theme
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

import java.time.LocalDateTime

@DataJpaTest
class DeleteParticipationMethodTest extends SpockTest {
    Institution institution = Mock()
    Theme theme = Mock()
    Activity otherActivity = Mock()
    Shift shift = Mock()
    Enrollment enrollment = Mock()

    def activity
    def volunteer
    def participation
    def otherParticipation
    def participationDto

    def setup() {
        otherActivity.getName() >> ACTIVITY_NAME_2
        theme.getState() >> Theme.State.APPROVED
        institution.getActivities() >> [otherActivity]
        
        given: "an activity"
        def themes = [theme]
        def activityDto = new ActivityDto()
        activityDto.name = ACTIVITY_NAME_1
        activityDto.region = ACTIVITY_REGION_1
        activityDto.participantsNumberLimit = 2
        activityDto.description = ACTIVITY_DESCRIPTION_1
        activityDto.startingDate = DateHandler.toISOString(TWO_DAYS_AGO)
        activityDto.endingDate = DateHandler.toISOString(ONE_DAY_AGO)
        activityDto.applicationDeadline = DateHandler.toISOString(LocalDateTime.now().minusDays(3))
        activity = new Activity(activityDto, institution, themes)
        
        and: "a volunteer"
        volunteer = createVolunteer(USER_1_NAME, USER_1_PASSWORD, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        
        and: "participation requirements"
        participationDto = new ParticipationDto()
        participationDto.memberRating = 4
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.volunteerRating = 5
        participationDto.volunteerReview = VOLUNTEER_REVIEW

        shift.getActivity() >> activity
        shift.getParticipations() >> []
        enrollment.getVolunteer() >> volunteer
        enrollment.getShifts() >> [shift]
        
        and: "a participation is created"
        participation = new Participation(enrollment, shift, participationDto)
    }

    def "delete participation"() {
        when: "a participation is deleted"
        participation.delete()

        then: "shift is notified"
        1 * shift.removeParticipation(participation)
        and: "enrollment's participation reference is cleared"
        1 * enrollment.setParticipation(null)
    }

    def "delete one of multiple participations in activity"() {
        given: "another volunteer with their own enrollment mock"
        def otherVolunteer = createVolunteer(USER_2_NAME, USER_2_PASSWORD, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def otherEnrollment = Mock(Enrollment)
        otherEnrollment.getVolunteer() >> otherVolunteer
        otherEnrollment.getShifts() >> [shift]
        otherParticipation = new Participation(otherEnrollment, shift, participationDto)

        when: "one participation is deleted"
        participation.delete()

        then: "the specific participation is removed from shift"
        1 * shift.removeParticipation(participation)
        0 * shift.removeParticipation(otherParticipation)
        
        and: "the deleted participation clears its enrollment reference"
        1 * enrollment.setParticipation(null)
        0 * otherEnrollment.setParticipation(null)
    }

    def "delete one of multiple participations in volunteer"() {
        given: "another participation for the same volunteer with a separate enrollment mock"
        def otherEnrollment = Mock(Enrollment)
        otherEnrollment.getVolunteer() >> volunteer
        otherEnrollment.getShifts() >> [shift]
        otherParticipation = new Participation(otherEnrollment, shift, participationDto)

        when: "one participation is deleted"
        participation.delete()

        then: "shift removal was triggered only for the deleted one"
        1 * shift.removeParticipation(participation)
        0 * shift.removeParticipation(otherParticipation)
        
        and: "only the deleted participation's enrollment is cleared"
        1 * enrollment.setParticipation(null)
        0 * otherEnrollment.setParticipation(null)
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}