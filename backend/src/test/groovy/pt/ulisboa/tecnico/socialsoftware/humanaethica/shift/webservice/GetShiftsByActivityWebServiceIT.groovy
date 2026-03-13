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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GetShiftsByActivityWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port
    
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

        Shift shift = new Shift()
        shift.setActivity(activity)
        shift.setStartTime(IN_ONE_DAY)
        shift.setEndTime(IN_TWO_DAYS)
        shift.setParticipantsLimit(NUM_PARTICIPANTS_LIMIT)
        shift.setLocation(SHIFT_LOCATION_1)
        activity.getShifts().add(shift)
        shiftRepository.save(shift)
    }

    def "get shifts by activity as an unregistered user"() {
        when:
        def response = webClient.get()
                .uri("/activities/" + activity.id + "/shifts")
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        response.size() == 1
        response.get(0).location == SHIFT_LOCATION_1
        response.get(0).activityId == activity.id
        
        cleanup:
        deleteAll()
    }
    
    def "get shifts by activity as a registered user"() {
        given: 
        demoMemberLogin()

        when:
        def response = webClient.get()
                .uri("/activities/" + activity.id + "/shifts")
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        response.size() == 1
        response.get(0).location == SHIFT_LOCATION_1

        cleanup:
        deleteAll()
    }

    def "fail to get shifts for a non-existent activity id"() {
        given:
        demoMemberLogin()

        when:
        webClient.get()
                .uri("/activities/999999/shifts")
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        
        cleanup:
        deleteAll()
    }
}