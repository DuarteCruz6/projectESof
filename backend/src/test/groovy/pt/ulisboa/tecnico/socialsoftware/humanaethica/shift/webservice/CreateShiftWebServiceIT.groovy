package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.webservice
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import org.springframework.http.HttpStatus
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreateShiftWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def shiftDto
    def activity

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)
        
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                ONE_DAY_AGO, NOW, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activity.setState(Activity.State.APPROVED) 
        activityRepository.save(activity)

        shiftDto = createShiftDto(IN_ONE_DAY, IN_TWO_DAYS, NUM_PARTICIPANTS_LIMIT, SHIFT_LOCATION_1, activity)
    }
    
    def "login as member, and create a shift"() {
        given:
        demoMemberLogin()

        when:
        def response = webClient.post()
                .uri('/activities/{activityId}/shifts', activity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "check response data"
        response.startTime == DateHandler.toISOString(IN_ONE_DAY) 
        response.endTime == DateHandler.toISOString(IN_TWO_DAYS) 
        response.participantsLimit == NUM_PARTICIPANTS_LIMIT
        response.location == SHIFT_LOCATION_1
        response.activityId == activity.id
        
        and: 'check database data'
        shiftRepository.count() == 1
        def shift = shiftRepository.findAll().get(0)
        shift.getStartTime().withNano(0) == IN_ONE_DAY.withNano(0) 
        shift.getEndTime().withNano(0) == IN_TWO_DAYS.withNano(0) 
        shift.getParticipantsLimit() == NUM_PARTICIPANTS_LIMIT
        shift.getLocation() == SHIFT_LOCATION_1
        shift.getActivity().getId() == activity.id

        cleanup:
        deleteAll()
    }

    def "login as member, and create a shift with error"() {
        given: 'a member'
        demoMemberLogin()
        and: 'a shift with invalid participants limit'
        shiftDto.participantsLimit = 0

        when: 'the member registers the shift'
        webClient.post()
                .uri('/activities/{activityId}/shifts', activity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "check response status"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "login as volunteer, and create a shift"() {
        given: 'a volunteer'
        demoVolunteerLogin()

        when: 'the volunteer registers the shift'
        webClient.post()
                .uri('/activities/{activityId}/shifts', activity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def "login as admin, and create a shift"() {
        given: 'a demo'
        demoAdminLogin()

        when: 'the admin registers the shift'
        webClient.post()
                .uri('/activities/{activityId}/shifts', activity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then: "an error is returned"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

}
