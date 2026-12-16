
package com.tein.karardefteri.meeting;

import com.tein.karardefteri.common.exception.BusinessRuleViolationException;
import com.tein.karardefteri.meeting.dto.MeetingCreateRequest;
import com.tein.karardefteri.meeting.entity.Meeting;
import com.tein.karardefteri.meeting.repository.MeetingRepository;
import com.tein.karardefteri.meeting.service.MeetingService;
import com.tein.karardefteri.project.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeetingServiceTest {

    @Mock
    private MeetingRepository meetingRepository;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private MeetingService meetingService;

    private UUID meetingId;
    private UUID ownerId;
    private UUID anotherUserId;
    private UUID projectId;
    private Meeting meeting;

    @BeforeEach
    void setUp() throws Exception {
        meetingId = UUID.randomUUID();
        ownerId = UUID.randomUUID();
        anotherUserId = UUID.randomUUID();
        projectId = UUID.randomUUID();

        meeting = new Meeting();

        Field idField = Meeting.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(meeting, meetingId);

        meeting.setProjectId(projectId);
        meeting.setCreatedBy(ownerId);
        meeting.setTitle("Test ToplantÄ±sÄ±");
        meeting.setArchived(false);

        lenient().when(meetingRepository.findById(meetingId))
                .thenReturn(Optional.of(meeting));
    }

    @Test
    void ownerCanUpdateMeeting() {
        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.updateMeeting(
                meetingId, "Yeni BaÅŸlÄ±k", "AÃ§Ä±klama", ownerId, false);

        assertEquals("Yeni BaÅŸlÄ±k", result.getTitle());
        verify(meetingRepository).save(meeting);
    }

    @Test
    void anotherUserCannotUpdateMeeting() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeeting(
                        meetingId, "Yeni BaÅŸlÄ±k", "AÃ§Ä±klama",
                        anotherUserId, false));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void adminCanUpdateMeeting() {
        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.updateMeeting(
                meetingId, "Admin BaÅŸlÄ±ÄŸÄ±", "AÃ§Ä±klama", anotherUserId, true);

        assertEquals("Admin BaÅŸlÄ±ÄŸÄ±", result.getTitle());
        verify(meetingRepository).save(meeting);
    }

    @Test
    void missingMeetingReturns404() {
        when(meetingRepository.findById(meetingId))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeeting(
                        meetingId, "BaÅŸlÄ±k", "AÃ§Ä±klama", ownerId, false));
    }

    @Test
    void archivedMeetingCannotBeUpdated() {
        meeting.setArchived(true);

        assertThrows(BusinessRuleViolationException.class, () ->
                meetingService.updateMeeting(
                        meetingId, "Yeni BaÅŸlÄ±k", "AÃ§Ä±klama", ownerId, false));
    }

    @Test
    void ownerCanArchiveMeeting() {
        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        meetingService.archiveMeeting(meetingId, ownerId, false);

        assertTrue(meeting.isArchived());
        verify(meetingRepository).save(meeting);
    }

    @Test
    void anotherUserCannotArchiveMeeting() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.archiveMeeting(meetingId, anotherUserId, false));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void adminCanArchiveMeeting() {
        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        meetingService.archiveMeeting(meetingId, anotherUserId, true);

        assertTrue(meeting.isArchived());
        verify(meetingRepository).save(meeting);
    }

    @Test
    void alreadyArchivedMeetingCannotBeArchivedAgain() {
        meeting.setArchived(true);

        assertThrows(BusinessRuleViolationException.class, () ->
                meetingService.archiveMeeting(meetingId, ownerId, false));
    }

    @Test
    void createMeetingWithValidProject() {
        MeetingCreateRequest request = new MeetingCreateRequest();
        request.setProjectId(projectId);
        request.setTitle("Yeni ToplantÄ±");

        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), any()))
                .thenReturn(1);

        when(jdbcTemplate.queryForObject(
                contains("created_by"),
                eq(Boolean.class),
                eq(projectId),
                eq(ownerId)
        )).thenReturn(true);

        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.createMeeting(request, ownerId);

        assertEquals("Yeni ToplantÄ±", result.getTitle());
        assertEquals(projectId, result.getProjectId());
        assertEquals(ownerId, result.getCreatedBy());
        verify(meetingRepository).save(any(Meeting.class));
    }

    @Test
    void createMeetingWithMissingProjectReturns404() {
        MeetingCreateRequest request = new MeetingCreateRequest();
        request.setProjectId(projectId);
        request.setTitle("Yeni ToplantÄ±");

        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), any()))
                .thenReturn(0);

        assertThrows(ResponseStatusException.class, () ->
                meetingService.createMeeting(request, ownerId));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void createMeetingWithAnotherUsersProjectReturns403() {
        MeetingCreateRequest request = new MeetingCreateRequest();
        request.setProjectId(projectId);
        request.setTitle("Yeni ToplantÄ±");

        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                any()
        )).thenReturn(1);

        when(jdbcTemplate.queryForObject(
                contains("created_by"),
                eq(Boolean.class),
                eq(projectId),
                eq(ownerId)
        )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                ()-> meetingService.createMeeting(request, ownerId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(meetingRepository, never()).save(any());
    }

    @Test
    void createMeetingWithBlankTitleReturns400() {
        MeetingCreateRequest request = new MeetingCreateRequest();
        request.setProjectId(projectId);
        request.setTitle(" ");

        assertThrows(ResponseStatusException.class, () ->
                meetingService.createMeeting(request, ownerId));
    }

    @Test
    void createMeetingWithTooLongTitleReturns400() {
        MeetingCreateRequest request = new MeetingCreateRequest();
        request.setProjectId(projectId);
        request.setTitle("A".repeat(201));

        assertThrows(ResponseStatusException.class, () ->
                meetingService.createMeeting(request, ownerId));
    }

    @Test
    void updateMeetingWithBlankTitleReturns400() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeeting(
                        meetingId, " ", "AÃ§Ä±klama", ownerId, false));
    }

    @Test
    void updateMeetingWithTooLongTitleReturns400() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeeting(
                        meetingId, "A".repeat(201), "AÃ§Ä±klama", ownerId, false));
    }

    @Test
    void ownerCanUpdateMeetingNotes() {
        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(false);

        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.updateMeetingNotes(
                meetingId, "Yeni toplantÄ± notlarÄ±", ownerId, false);

        assertEquals("Yeni toplantÄ± notlarÄ±", result.getNotes());
        verify(meetingRepository).save(meeting);
    }

    @Test
    void ownerCanClearMeetingNotes() {
        meeting.setNotes("Eski notlar");

        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(false);

        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.updateMeetingNotes(
                meetingId, null, ownerId, false);

        assertNull(result.getNotes());
        verify(meetingRepository).save(meeting);
    }

    @Test
    void anotherUserCannotUpdateMeetingNotes() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeetingNotes(
                        meetingId, "Yeni notlar", anotherUserId, false));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void adminCanUpdateMeetingNotes() {
        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(false);

        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.updateMeetingNotes(
                meetingId, "Admin notlarÄ±", anotherUserId, true);

        assertEquals("Admin notlarÄ±", result.getNotes());
    }

    @Test
    void archivedMeetingCannotUpdateNotes() {
        meeting.setArchived(true);

        assertThrows(BusinessRuleViolationException.class, () ->
                meetingService.updateMeetingNotes(
                        meetingId, "Yeni notlar", ownerId, false));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void archivedProjectCannotUpdateMeetingNotes() {
        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(true);

        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeetingNotes(
                        meetingId, "Yeni notlar", ownerId, false));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void notesLongerThan20000CharactersReturns400() {
        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(false);

        assertThrows(ResponseStatusException.class, () ->
                meetingService.updateMeetingNotes(
                        meetingId, "A".repeat(20001), ownerId, false));

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void notesWith20000CharactersCanBeSaved() {
        String notes = "A".repeat(20000);

        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(false);

        when(meetingRepository.save(any(Meeting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = meetingService.updateMeetingNotes(
                meetingId, notes, ownerId, false);

        assertEquals(20000, result.getNotes().length());
    }

    @Test
    void getMeetingsUsesPaginationAndSorting() {
        Page<Meeting> expectedPage = new PageImpl<>(List.of(meeting));

        when(meetingRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(expectedPage);

        Page<Meeting> result = meetingService.getMeetings(
                null, null, null, null, false, 0, 10);

        assertEquals(1, result.getTotalElements());

        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(meetingRepository).findAll(
                any(Specification.class),
                pageableCaptor.capture()
        );

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals("DESC",
                pageable.getSort().getOrderFor("meetingAt").getDirection().name());
        assertEquals("DESC",
                pageable.getSort().getOrderFor("id").getDirection().name());
    }

    @Test
    void getMeetingsWithFromDateAfterToDateReturns400() {
        OffsetDateTime from = OffsetDateTime.parse("2026-11-20T10:00:00+03:00");
        OffsetDateTime to = OffsetDateTime.parse("2026-11-20T10:00:00+03:00");

        assertThrows(ResponseStatusException.class, () ->
                meetingService.getMeetings(
                        null, null, from, to, false, 0, 10));

        verify(meetingRepository, never()).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void getMeetingsWithNegativePageReturns400() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.getMeetings(
                        null, null, null, null, false, -1, 10));
    }

    @Test
    void getMeetingsWithZeroSizeReturns400() {
        assertThrows(ResponseStatusException.class, () ->
                meetingService.getMeetings(
                        null, null, null, null, false, 0, 0));
    }

    @Test
    void archivedProjectCannotCreateMeeting() {
        MeetingCreateRequest request = new MeetingCreateRequest();
        request.setProjectId(projectId);
        request.setTitle("Yeni ToplantÄ±");

        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                eq(projectId)
        )).thenReturn(1);

        when(jdbcTemplate.queryForObject(
                contains("created_by"),
                eq(Boolean.class),
                eq(projectId),
                eq(ownerId)
        )).thenReturn(true);

        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                ()-> meetingService.createMeeting(request, ownerId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(meetingRepository, never()).save(any());
    }

    @Test
    void archivedProjectCannotUpdateMeeting() {
        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                ()-> meetingService.updateMeeting(
                        meetingId,
                        "Yeni BaÅŸlÄ±k",
                        "AÃ§Ä±klama",
                        ownerId,
                        false
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(meetingRepository, never()).save(any());
    }

    @Test
    void archivedProjectCannotArchiveMeeting() {
        when(jdbcTemplate.queryForObject(
                contains("SELECT archived"),
                eq(Boolean.class),
                eq(projectId)
        )).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                ()-> meetingService.archiveMeeting(
                        meetingId,
                        ownerId,
                        false
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(meetingRepository, never()).save(any());
    }
}
