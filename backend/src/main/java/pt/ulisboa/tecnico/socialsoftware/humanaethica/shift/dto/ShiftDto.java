package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ShiftDto {

    private Integer id;
    private String startTime;
    private String endTime;
    private Integer participantsLimit;
    private String location;
    private Integer activityId;
    private List<ParticipationDto> participations = new ArrayList<>();
    private List<Integer> enrollmentIds;

    public ShiftDto() {}

    public ShiftDto(Shift shift) {
        this.id = shift.getId();
        this.startTime = DateHandler.toISOString(shift.getStartTime());
        this.endTime = DateHandler.toISOString(shift.getEndTime());
        this.participantsLimit = shift.getParticipantsLimit();
        this.location = shift.getLocation();
        this.activityId = shift.getActivity().getId();
        this.participations = shift.getParticipations().stream()
                    .map(p -> new ParticipationDto(p, p.getVolunteer().getRole())) 
                    .collect(Collectors.toList());
        this.enrollmentIds = shift.getEnrollments().stream()
                .map(enrollment -> enrollment.getId())
                .toList();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public Integer getParticipantsLimit() {
        return participantsLimit;
    }

    public void setParticipantsLimit(Integer participantsLimit) {
        this.participantsLimit = participantsLimit;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getActivityId() {
        return activityId;
    }

    public void setActivityId(Integer activityId) {
        this.activityId = activityId;
    }

    public List<ParticipationDto> getParticipations() {
        return participations;
    }

    public void setParticipations(List<ParticipationDto> participations) {
        this.participations = participations;
    }
    
    public void addParticipation(ParticipationDto participation) {
        this.participations.add(participation);
    }
    
    public void removeParticipation(ParticipationDto participation) {
        this.participations.remove(participation);
    }
    
    public List<Integer> getEnrollmentIds() {
        return enrollmentIds;
    }

    public void setEnrollmentIds(List<Integer> enrollmentIds) {
        this.enrollmentIds = enrollmentIds;
    }
}
