package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.webservice

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreateParticipationWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def shift
    def enrollmentId
    def participationDtoMember

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                NOW.plusDays(1), NOW.plusDays(2), NOW.plusDays(3), null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activity.setState(Activity.State.APPROVED)
        activityRepository.save(activity)
        
        shift = new Shift()
        shift.setActivity(activity)
        shift.setStartTime(NOW.plusDays(2))
        shift.setEndTime(NOW.plusDays(3))
        shift.setParticipantsLimit(5)
        shift.setLocation(SHIFT_LOCATION_1)
        shiftRepository.save(shift)

        def volunteer = authUserService.loginDemoVolunteerAuth().getUser()
        
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.volunteerId = volunteer.getId()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        enrollmentDto.activityId = activity.id
        enrollmentDto.setShifts(List.of(new ShiftDto(shift)))

        def createdEnrollment = enrollmentService.createEnrollment(volunteer.id, enrollmentDto)
        enrollmentId = createdEnrollment.id

        activity.setApplicationDeadline(NOW.minusDays(5))
        activity.setStartingDate(NOW.minusDays(4))
        activity.setEndingDate(NOW.minusDays(3))
        activityRepository.save(activity)

        shift.setStartTime(NOW.minusDays(4))
        shift.setEndTime(NOW.minusDays(3))
        shiftRepository.save(shift)

        participationDtoMember = new ParticipationDto()
        participationDtoMember.memberRating = 5
        participationDtoMember.memberReview = MEMBER_REVIEW
        participationDtoMember.volunteerId = volunteer.id
    }

    def 'member create participation'() {
        given: 'a member login'
        demoMemberLogin()

        when:
        def response = webClient.post()
                .uri('/shifts/' + shift.id + '/enrollment/' + enrollmentId + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        response.memberRating == 5
        response.memberReview == MEMBER_REVIEW
        and:
        participationRepository.count() == 1
        
        cleanup:
        deleteAll()
    }

    def 'member create participation with error'() {
        given: 'a member login and an invalid rating'
        demoMemberLogin()
        participationDtoMember.memberRating = 10

        when:
        webClient.post()
                .uri('/shifts/' + shift.id + '/enrollment/' + enrollmentId + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        participationRepository.count() == 0
        
        cleanup:
        deleteAll()
    }

    def 'volunteer cannot create participation'() {
        given: 'a volunteer login'
        demoVolunteerLogin()

        when:
        webClient.post()
                .uri('/shifts/' + shift.id + '/enrollment/' + enrollmentId + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        participationRepository.count() == 0
        
        cleanup:
        deleteAll()
    }

    def 'admin cannot create participation'() {
        given: 'an admin login'
        demoAdminLogin()

        when:
        webClient.post()
                .uri('/shifts/' + shift.id + '/enrollment/' + enrollmentId + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        participationRepository.count() == 0
        
        cleanup:
        deleteAll()
    }
}