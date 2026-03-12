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
class GetShiftsByActivityWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port
    
    def shift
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

        shift = createShift(activity, IN_ONE_DAY, IN_TWO_DAYS, NUM_PARTICIPANTS_LIMIT, SHIFT_LOCATION_1)
    }

    def "get shifts by activity as an unregistered user"() {
        when:
        def response = webClient.get()
                .uri('/activities/{activityId}/shifts', activity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "check response against Shift properties"
        response.size() == 1
        response.get(0).location == SHIFT_LOCATION_1
        response.get(0).participantsLimit == NUM_PARTICIPANTS_LIMIT
        response.get(0).activityId == activity.id
        DateHandler.toLocalDateTime(response.get(0).startTime).withNano(0) == IN_ONE_DAY.withNano(0)
        DateHandler.toLocalDateTime(response.get(0).endTime).withNano(0) == IN_TWO_DAYS.withNano(0)

        cleanup:
        deleteAll()
    }
    
    def "get shifts by activity as a registered user"() {
        given: 
        demoMemberLogin()

        when:
        def response = webClient.get()
                .uri('/activities/{activityId}/shifts', activity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "check response is successful for an authenticated user"
        response.size() == 1
        response.get(0).location == SHIFT_LOCATION_1
        response.get(0).participantsLimit == NUM_PARTICIPANTS_LIMIT
        response.get(0).activityId == activity.id
        DateHandler.toLocalDateTime(response.get(0).startTime).withNano(0) == IN_ONE_DAY.withNano(0)
        DateHandler.toLocalDateTime(response.get(0).endTime).withNano(0) == IN_TWO_DAYS.withNano(0)
        
        cleanup:
        deleteAll()
    }

    def "get shifts by activity when there are no shifts"() {
        given: "a new activity with absolutely no shifts associated"
        def emptyActivityDto = createActivityDto(ACTIVITY_NAME_2, ACTIVITY_REGION_2, 5, ACTIVITY_DESCRIPTION_2,
                ONE_DAY_AGO, NOW, IN_THREE_DAYS, null)
        def emptyActivity = new Activity(emptyActivityDto, activity.getInstitution(), new ArrayList<>())
        emptyActivity.setState(Activity.State.APPROVED) 
        activityRepository.save(emptyActivity)

        when:
        def response = webClient.get()
                .uri('/activities/{activityId}/shifts', emptyActivity.id)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "the response is a successful, but empty list"
        response != null
        response.size() == 0

        cleanup:
        deleteAll()
    }

    def "fail to get shifts for a non-existent activity id"() {
        when:
        def response = webClient.get()
                .uri('/activities/{activityId}/shifts', 999999)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then: "an exception is thrown"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        error.getResponseBodyAsString().contains("Activity not found")

        cleanup:
        deleteAll()
    }
}