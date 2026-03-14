package pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation

@DataJpaTest
class VolunteerMethodTest extends SpockTest {

    def "getParticipations returns empty when volunteer has no enrollments"() {
        given:
        def volunteer = new Volunteer()

        when:
        def result = volunteer.getParticipations()

        then:
        result.isEmpty()
    }

    def "getParticipations returns participation when enrollment has one"() {
        given:
        def volunteer = new Volunteer()
        def participation = Mock(Participation)
        def enrollment = Mock(Enrollment)
        enrollment.getParticipation() >> participation
        volunteer.addEnrollment(enrollment)

        when:
        def result = volunteer.getParticipations()

        then:
        result.size() == 1
        result.contains(participation)
    }

    def "getParticipations filters out enrollments without participation"() {
        given:
        def volunteer = new Volunteer()

        def enrollmentWithParticipation = Mock(Enrollment)
        def participation = Mock(Participation)
        enrollmentWithParticipation.getParticipation() >> participation

        def enrollmentWithoutParticipation = Mock(Enrollment)
        enrollmentWithoutParticipation.getParticipation() >> null

        volunteer.addEnrollment(enrollmentWithParticipation)
        volunteer.addEnrollment(enrollmentWithoutParticipation)

        when:
        def result = volunteer.getParticipations()

        then:
        result.size() == 1
        result.contains(participation)
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}