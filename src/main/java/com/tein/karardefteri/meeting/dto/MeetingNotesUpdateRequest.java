package com.tein.karardefteri.meeting.dto;

public class MeetingNotesUpdateRequest{
    private String notes;

    public MeetingNotesUpdateRequest() {
    }
    public String getNotes(){
        return notes;
    }
    public void setNotes(String notes){
        this.notes=notes;
    }
}