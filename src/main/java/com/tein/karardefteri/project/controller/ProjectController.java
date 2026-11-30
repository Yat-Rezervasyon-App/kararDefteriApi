
package com.tein.karardefteri.project.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.tein.karardefteri.common.exception.InvalidRequestException;
import com.tein.karardefteri.project.dto.ProjectRequestDto;
import com.tein.karardefteri.project.dto.ProjectResponseDto;
import com.tein.karardefteri.project.service.ProjectService;
import com.tein.karardefteri.user.dto.UserResponseDTO;
import com.tein.karardefteri.user.entity.UserRole;
import com.tein.karardefteri.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@SecurityRequirement(name = "sessionCookie")
@RestController
@RequestMapping("/api/projects")
@Tag(name = "Projects", description = "Proje yönetimi işlemleri")
public class ProjectController {

    private final ProjectService projectService;
    private final UserService userService;

    public ProjectController(
            ProjectService projectService,
            UserService userService) {
        this.projectService = projectService;
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Proje oluştur",
            description = "Giriş yapmış kullanıcı adına yeni proje oluşturur. createdBy bilgisi oturumdan alınır."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Proje oluşturuldu"),
            @ApiResponse(responseCode = "400", description = "Geçersiz istek"),
            @ApiResponse(responseCode = "401", description = "Giriş gerekli")
    })
    public ProjectResponseDto create(
            @Valid @RequestBody ProjectRequestDto request) {

        UserResponseDTO currentUser = getCurrentUser();

        return projectService.create(request, currentUser.id());
    }


    @GetMapping
    @Operation(
            summary = "Projeleri listele",
            description = "Proje adına ve arşiv durumuna göre filtreler. Sayfalama desteklenir."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proje listesi"),
            @ApiResponse(responseCode = "400", description = "Geçersiz sayfalama"),
            @ApiResponse(responseCode = "401", description = "Giriş gerekli")
    })
    public Page<ProjectResponseDto> findAll(
            @Parameter(description = "Proje adında aranacak metin")
            @RequestParam(required = false) String name,

            @Parameter(description = "Arşiv durumu. Varsayılan false")
            @RequestParam(defaultValue = "false") boolean archived,

            @Parameter(hidden = true)
            @RequestParam(name = "page", required = false) Integer requestedPage,

            @Parameter(hidden = true)
            @RequestParam(name = "size", required = false) Integer requestedSize,

            @Parameter(description = "Sayfa numarası ve boyutu")
            @PageableDefault(
                    size = 10,
                    sort = {"createdAt", "id"},
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        if ((requestedPage != null && requestedPage < 0)
                || (requestedSize != null
                && (requestedSize < 1 || requestedSize > 100))
                || pageable.getPageNumber() < 0
                || pageable.getPageSize() < 1
                || pageable.getPageSize() > 100) {

            throw new InvalidRequestException(
                    "INVALID_PAGINATION",
                    "Sayfa numarası veya sayfa boyutu geçersiz."
            );
        }

        return projectService.findAll(name, archived, pageable);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Proje detayını getir",
            description = "ID üzerinden proje detayını getirir. Arşivlenmiş projeler de okunabilir."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proje bulundu"),
            @ApiResponse(responseCode = "401", description = "Giriş gerekli"),
            @ApiResponse(responseCode = "404", description = "Proje bulunamadı")
    })
    public ProjectResponseDto findById(
            @Parameter(description = "Proje UUID değeri")
            @PathVariable UUID id) {
        return projectService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Projeyi güncelle",
            description = "Proje sahibi veya ADMIN rolündeki kullanıcı güncelleyebilir. Arşivlenmiş projeler güncellenemez."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proje güncellendi"),
            @ApiResponse(responseCode = "401", description = "Giriş gerekli"),
            @ApiResponse(responseCode = "403", description = "Güncelleme yetkisi yok"),
            @ApiResponse(responseCode = "404", description = "Proje bulunamadı"),
            @ApiResponse(responseCode = "409", description = "Proje arşivlenmiş")
    })
    public ProjectResponseDto update(
            @PathVariable UUID id,
            @Valid @RequestBody ProjectRequestDto request
    ) {
        UserResponseDTO currentUser = getCurrentUser();
        boolean isAdmin = currentUser.role() == UserRole.ADMIN;

        return projectService.update(
                id,
                request,
                currentUser.id(),
                isAdmin
        );
    }

    @PatchMapping("/{id}/archive")
    @Operation(
            summary = "Projeyi arşivle",
            description = "Proje sahibi veya ADMIN rolündeki kullanıcı projeyi arşivleyebilir."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proje arşivlendi"),
            @ApiResponse(responseCode = "401", description = "Giriş gerekli"),
            @ApiResponse(responseCode = "403", description = "Arşivleme yetkisi yok"),
            @ApiResponse(responseCode = "404", description = "Proje bulunamadı"),
            @ApiResponse(responseCode = "409", description = "Proje zaten arşivlenmiş")
    })
    public ProjectResponseDto archive(@PathVariable UUID id) {
        UserResponseDTO currentUser = getCurrentUser();
        boolean isAdmin = currentUser.role() == UserRole.ADMIN;

        return projectService.archive(id, currentUser.id(), isAdmin);
    }

    private UserResponseDTO getCurrentUser() {
        Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        return userService.getCurrentUser(authentication.getName());
    }
}
