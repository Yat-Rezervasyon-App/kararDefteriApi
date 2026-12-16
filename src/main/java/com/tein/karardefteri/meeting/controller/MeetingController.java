
package com.tein.karardefteri.meeting.controller;

import com.tein.karardefteri.meeting.dto.MeetingCreateRequest;
import com.tein.karardefteri.meeting.dto.MeetingDetailResponseDto;
import com.tein.karardefteri.meeting.dto.MeetingNotesUpdateRequest;
import com.tein.karardefteri.meeting.dto.MeetingUpdateRequest;
import com.tein.karardefteri.meeting.entity.Meeting;
import com.tein.karardefteri.meeting.service.MeetingService;
import com.tein.karardefteri.user.entity.User;
import com.tein.karardefteri.user.repository.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/meetings")
public class MeetingController {

    private final MeetingService meetingService;
    private final UserRepository userRepository;

    public MeetingController(
            MeetingService meetingService,
            UserRepository userRepository
    ) {
        this.meetingService = meetingService;
        this.userRepository = userRepository;
    }

    @GetMapping
    @Operation(
            summary = "Toplantıları listele",
            description = "Toplantıları proje, başlık, tarih aralığı ve arşiv durumuna göre filtreler. from dahil, to hariç olacak şekilde çalışır. Varsayılan olarak arşivlenmemiş toplantılar listelenir. Sayfalama page ve size parametreleriyle yapılır."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Toplantılar başarıyla listelendi",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Page.class)
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Geçersiz tarih aralığı veya sayfalama parametresi"),
            @ApiResponse(responseCode = "401", description = "Oturum bulunamadı"),
            @ApiResponse(responseCode = "404", description = "Belirtilen proje bulunamadı")
    })
    public ResponseEntity<Page<Meeting>> getAllMeetings(
            @Parameter(description = "Projeye göre filtreleme")
            @RequestParam(required = false) UUID projectId,

            @Parameter(description = "Toplantı başlığına göre arama")
            @RequestParam(required = false) String title,

            @Parameter(description = "Başlangıç tarihi (dahil), ISO-8601")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime from,

            @Parameter(description = "Bitiş tarihi (hariç), ISO-8601")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime to,

            @Parameter(description = "Arşivlenmiş toplantılar da listelensin mi?")
            @RequestParam(defaultValue = "false") Boolean archived,

            @Parameter(description = "Sayfa numarası, varsayılan 0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Sayfa başına kayıt sayısı, varsayılan 20")
            @RequestParam(defaultValue = "20") int size,

            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(
                meetingService.getMeetings(
                        projectId, title, from, to, archived, page, size
                )
        );
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Toplantı detayını getir",
            description = "Belirtilen toplantının detaylarını ve ilişkili temel proje bilgilerini getirir."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Toplantı detayı getirildi",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = MeetingDetailResponseDto.class)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Oturum bulunamadı"),
            @ApiResponse(responseCode = "404", description = "Toplantı veya ilişkili proje bulunamadı")
    })
    public ResponseEntity<MeetingDetailResponseDto> getMeeting(
            @Parameter(description = "Toplantı UUID bilgisi")
            @PathVariable UUID id,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(
                meetingService.getMeetingDetailById(id)
        );
    }

    @PostMapping
    @Operation(
            summary = "Yeni toplantı oluştur",
            description = "Yeni bir toplantı kaydı oluşturur. projectId, title ve meetingAt zorunludur. Oluşturan kullanıcı oturumdan alınır."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Toplantı oluşturma bilgileri",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = MeetingCreateRequest.class),
                    examples = @ExampleObject(
                            name = "Toplantı oluşturma örneği",
                            value = """
                                    {
                                      "projectId": "11111111-1111-1111-1111-111111111111",
                                      "title": "Haftalık proje toplantısı",
                                      "meetingAt": "2026-11-20T14:00:00+03:00",
                                      "description": "Haftalık ilerleme değerlendirmesi",
                                      "notes": "Görevler ve sonraki adımlar görüşülecek."
                                    }
                                    """
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Toplantı oluşturuldu",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Meeting.class),
                            examples = @ExampleObject(
                                    name = "Başarılı toplantı oluşturma",
                                    value = """
                                            {
                                              "id": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                                              "projectId": "11111111-1111-1111-1111-111111111111",
                                              "title": "Haftalık proje toplantısı",
                                              "meetingAt": "2026-11-20T14:00:00+03:00",
                                              "description": "Haftalık ilerleme değerlendirmesi",
                                              "notes": "Görevler ve sonraki adımlar görüşülecek.",
                                              "createdBy": "22222222-2222-2222-2222-222222222222",
                                              "archived": false,
                                              "createdAt": "2026-11-18T10:00:00+03:00",
                                              "updatedAt": "2026-11-18T10:00:00+03:00"
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Geçersiz toplantı bilgileri"),
            @ApiResponse(responseCode = "401", description = "Oturum bulunamadı"),
            @ApiResponse(responseCode = "404", description = "Belirtilen proje bulunamadı")
    })
    public ResponseEntity<Meeting> createMeeting(
            @Valid @RequestBody MeetingCreateRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Meeting meeting = meetingService.createMeeting(
                request, currentUser.getId()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(meeting);
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Toplantıyı güncelle",
            description = "Toplantının başlık ve açıklama bilgilerini günceller. Toplantıyı oluşturan kullanıcı veya ADMIN rolündeki kullanıcı güncelleme yapabilir."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Toplantının güncellenecek başlık ve açıklama bilgileri",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = MeetingUpdateRequest.class),
                    examples = @ExampleObject(
                            name = "Toplantı güncelleme örneği",
                            value = """
                                    {
                                      "title": "Güncellenmiş toplantı başlığı",
                                      "description": "Güncellenmiş toplantı açıklaması"
                                    }
                                    """
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Toplantı güncellendi",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Meeting.class)
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Geçersiz güncelleme bilgileri"),
            @ApiResponse(responseCode = "401", description = "Oturum bulunamadı"),
            @ApiResponse(responseCode = "403", description = "Bu toplantıyı güncelleme yetkiniz yok"),
            @ApiResponse(responseCode = "404", description = "Toplantı bulunamadı"),
            @ApiResponse(responseCode = "409", description = "Arşivlenmiş toplantı güncellenemez")
    })
    public ResponseEntity<Meeting> updateMeeting(
            @Parameter(description = "Toplantı UUID bilgisi")
            @PathVariable UUID id,
            @Valid @RequestBody MeetingUpdateRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean isAdmin = "ADMIN".equals(currentUser.getRole().name());

        Meeting meeting = meetingService.updateMeeting(
                id,
                request.getTitle(),
                request.getDescription(),
                currentUser.getId(),
                isAdmin
        );

        return ResponseEntity.ok(meeting);
    }

    @PatchMapping("/{id}/notes")
    @Operation(
            summary = "Toplantı notlarını güncelle",
            description = "Toplantının notlarını günceller. Toplantıyı oluşturan kullanıcı veya ADMIN rolündeki kullanıcı işlem yapabilir."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Güncellenecek toplantı notları",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = MeetingNotesUpdateRequest.class),
                    examples = @ExampleObject(
                            name = "Not güncelleme örneği",
                            value = """
                                    {
                                      "notes": "Toplantıda alınan kararlar ve görevler güncellendi."
                                    }
                                    """
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Toplantı notları güncellendi",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Meeting.class)
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Notlar 20000 karakter sınırını aşamaz"),
            @ApiResponse(responseCode = "401", description = "Oturum bulunamadı"),
            @ApiResponse(responseCode = "403", description = "Notları güncelleme yetkiniz yok"),
            @ApiResponse(responseCode = "404", description = "Toplantı bulunamadı"),
            @ApiResponse(responseCode = "409", description = "Arşivlenmiş toplantının notları güncellenemez")
    })
    public ResponseEntity<Meeting> updateMeetingNotes(
            @Parameter(description = "Toplantı UUID bilgisi")
            @PathVariable UUID id,
            @RequestBody MeetingNotesUpdateRequest request,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean isAdmin = "ADMIN".equals(currentUser.getRole().name());

        Meeting meeting = meetingService.updateMeetingNotes(
                id,
                request.getNotes(),
                currentUser.getId(),
                isAdmin
        );

        return ResponseEntity.ok(meeting);
    }

    @PatchMapping("/{id}/archive")
    @Operation(
            summary = "Toplantıyı arşivle",
            description = "Toplantıyı arşivler. Toplantıyı oluşturan kullanıcı veya ADMIN rolündeki kullanıcı işlem yapabilir."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Toplantı arşivlendi",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Meeting.class)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Oturum bulunamadı"),
            @ApiResponse(responseCode = "403", description = "Toplantıyı arşivleme yetkiniz yok"),
            @ApiResponse(responseCode = "404", description = "Toplantı bulunamadı"),
            @ApiResponse(responseCode = "409", description = "Toplantı zaten arşivlenmiş")
    })
    public ResponseEntity<Meeting> archiveMeeting(
            @Parameter(description = "Toplantı UUID bilgisi")
            @PathVariable UUID id,
            Authentication authentication
    ) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean isAdmin = "ADMIN".equals(currentUser.getRole().name());

        Meeting meeting = meetingService.archiveMeeting(
                id, currentUser.getId(), isAdmin
        );

        return ResponseEntity.ok(meeting);
    }

    private User getCurrentUser(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        return userRepository.findByEmail(authentication.getName())
                .orElse(null);
    }
}
