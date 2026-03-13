package pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain

import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import spock.lang.Specification

class GetEnrollmentsMethodTest extends Specification {

    def "getEnrollments returns empty list when activity has no shifts"() {
        given:
        def activity = new Activity()

        when:
        def result = activity.getEnrollments()

        then:
        result.isEmpty()
    }

    def "getEnrollments returns enrollments from a single shift"() {
        given:
        def enrollment = Mock(Enrollment)
        def shift = Mock(Shift)
        shift.getEnrollments() >> [enrollment]

        def activity = new Activity()
        activity.addShift(shift)

        when:
        def result = activity.getEnrollments()

        then:
        result.size() == 1
        result.contains(enrollment)
    }

    def "getEnrollments returns deduplicated enrollments across multiple shifts"() {
        given: "an enrollment that spans two shifts"
        def sharedEnrollment = Mock(Enrollment)
        def exclusiveEnrollment = Mock(Enrollment)

        def shift1 = Mock(Shift)
        shift1.getEnrollments() >> [sharedEnrollment]

        def shift2 = Mock(Shift)
        shift2.getEnrollments() >> [sharedEnrollment, exclusiveEnrollment]

        def activity = new Activity()
        activity.addShift(shift1)
        activity.addShift(shift2)

        when:
        def result = activity.getEnrollments()

        then: "sharedEnrollment appears only once"
        result.size() == 2
        result.contains(sharedEnrollment)
        result.contains(exclusiveEnrollment)
    }
}